package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantSpec;
import fr.wecraft.rebirth.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Cœur de colonie, remis à l'équipage quand deux officiers décrètent un monde apte à la colonisation. Posé là-bas, il monte la pièce
 * centrale autour de lui et ouvre un dôme où l'on respire et où la loi du monde s'arrête. On y fabrique les modules préfabriqués, et
 * un officier y déclare la colonie ouverte : c'est ainsi que l'équipage dit « ici ».
 */
public class Colonie extends GiantCoreBlockEntity {
    public static final GiantSpec SPEC = new GiantSpec("coeur_colonie", 5, 7, 5);
    public static final int RAYON = 24;
    /** Chaque essence confiée au cœur élargit le dôme de quatre blocs. */
    public static final List<String> ESSENCES = List.of("vie", "feu", "froid", "memoire");
    private record Zone(String nom, long vu, int rayon, int alerte) {}
    private static final Map<ResourceKey<Level>, Map<BlockPos, Zone>> ZONES = new HashMap<>();
    private String nom = "";
    private long jour = -1;
    private int gens;
    private boolean ouverte; private String par = ""; private int essences;
    /** Module en fabrication : lequel, ticks restants, durée totale. */
    private String travail = ""; private int reste, total;
    /** Alerte de la base : 0 aucune, 1 vigilance, 2 évacuation vers la pièce centrale. */
    private int alerte;
    public String nom() { return nom; }
    public boolean ouverte() { return ouverte; }
    /** Alerte de la colonie dont ce point est sous le dôme, ou 0. */
    public static int alerte(ServerLevel l, BlockPos p) { BlockPos z = zone(l, p); return z == null ? 0 : ZONES.get(l.dimension()).get(z).alerte(); }
    public int rayon() { return RAYON + 4 * Integer.bitCount(essences); }

    public Colonie(BlockPos p, BlockState s) { super(ModBlockEntities.COEUR_COLONIE.get(), p, s); }
    @Override public GiantSpec spec() { return SPEC; }
    @Override public double powerDemand() { return 0; }
    @Override public String runSound() { return "giant.hum"; }
    @Override protected float spinSpeed() { return 3f; }

    private static BlockPos zone(ServerLevel l, BlockPos p) {
        Map<BlockPos, Zone> z = ZONES.get(l.dimension()); if (z == null || z.isEmpty()) return null;
        for (var e : z.entrySet()) if (l.getGameTime() - e.getValue().vu() < 80 && e.getKey().distSqr(p) <= e.getValue().rayon() * e.getValue().rayon()) return e.getKey();
        return null;
    }
    /** Vrai sous le dôme d'une colonie : l'air y est bon, la loi du monde n'y entre pas. */
    public static boolean dans(ServerLevel l, BlockPos p) { return zone(l, p) != null; }
    /** Sous le dôme, ou à moins de {@code marge} blocs de son bord. */
    public static boolean proche(ServerLevel l, BlockPos p, int marge) { Map<BlockPos, Zone> z = ZONES.get(l.dimension()); if (z != null) for (var e : z.entrySet()) if (l.getGameTime() - e.getValue().vu() < 80 && Math.sqrt(e.getKey().distSqr(p)) <= e.getValue().rayon() + marge) return true; return false; }
    static String nom(ServerLevel l, BlockPos p) { BlockPos z = zone(l, p); return z == null ? "" : ZONES.get(l.dimension()).get(z).nom(); }
    /** Remet les cœurs que des décrets ont accordés. */
    @SubscribeEvent public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) { if (e.getServer().getTickCount() % 100 == 0 && !fr.wecraft.rebirth.nav.Navigation.coeurs().isEmpty()) CoeurItem.remettre(e.getServer(), false); }
    @SubscribeEvent public static void onStop(ServerStoppedEvent e) { ZONES.clear(); Bases.oublier(); }

    @Override
    protected void serverTick(ServerLevel l) {
        if (reste > 0 && --reste == 0) livrer(l); if (reste > 0 && ticks % 8 == 0) l.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.4, worldPosition.getZ() + 0.5, 3, 0.8, 0.5, 0.8, 0.1);
        if (ticks % 20 != 1) return;
        Mondes.Monde m = Mondes.de(l); running = m != null; intensity = running ? 1 : 0; if (!running) return;
        if (nom.isEmpty()) nom = "Colonie de " + m.planete;
        if (jour < 0) { jour = l.getServer().overworld().getDayTime() / 24000 + 1; setChanged(); }
        int R = rayon(); CompoundTag etat = new CompoundTag(); etat.putString("nom", nom); etat.putLong("jour", jour); etat.putBoolean("ouverte", ouverte); etat.putLong("pos", worldPosition.asLong()); fr.wecraft.rebirth.nav.Navigation.colonie(m.id, etat);
        ZONES.computeIfAbsent(l.dimension(), k -> new HashMap<>()).put(worldPosition.immutable(), new Zone(nom, l.getGameTime(), R, alerte));
        gens = (int) l.players().stream().filter(p -> !p.isSpectator() && p.blockPosition().distSqr(worldPosition) <= R * R).count();
        if (alerte > 0 && ticks % 100 == 1) for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(worldPosition) <= R * R) p.playNotifySound((alerte > 1 ? fr.wecraft.rebirth.registry.ModSounds.ALARM_4 : fr.wecraft.rebirth.registry.ModSounds.ALARM_2).get(), SoundSource.RECORDS, 0.7f, 1f);
        // la limite du dôme : un cercle de lueurs au sol, vu de près
        for (ServerPlayer p : l.players()) { double d = Math.sqrt(p.blockPosition().distSqr(worldPosition)); if (Math.abs(d - R) < 9) for (int i = 0; i < 10; i++) { double a = Math.atan2(p.getZ() - worldPosition.getZ() - 0.5, p.getX() - worldPosition.getX() - 0.5) + (l.random.nextDouble() - 0.5) * 0.9, x = worldPosition.getX() + 0.5 + Math.cos(a) * R, z = worldPosition.getZ() + 0.5 + Math.sin(a) * R; l.sendParticles(p, ParticleTypes.END_ROD, true, x, p.getY() + 0.2 + l.random.nextDouble() * 2.4, z, 1, 0, 0, 0, 0.004); } }
    }

    void nommer(String v) { String n = v.replaceAll("[\\p{Cntrl}§]", "").trim(); if (!n.isEmpty()) nom = n.length() > 32 ? n.substring(0, 32) : n; setChanged(); }
    /** Ouvre la colonie, ou la ferme. Renvoie une erreur, ou null. */
    @javax.annotation.Nullable String declarer(ServerLevel l, String qui) {
        Mondes.Monde m = Mondes.de(l); if (m == null || !running) return "Le Cœur ne bat qu'à la surface d'une planète.";
        ouverte = !ouverte; par = ouverte ? qui : ""; setChanged(); if (ouverte) { annoncer(l, m); return null; }
        dire(nom + " est fermée par " + qui + ".", "warn"); l.getServer().getPlayerList().broadcastSystemMessage(Component.literal(nom + " est fermée par " + qui + ".").withStyle(ChatFormatting.GRAY), false); return null;
    }
    void alerter(ServerLevel l, int n, String qui) {
        if (n == alerte) return; alerte = n; setChanged();
        if (n == 0) Bases.annoncer(l, this, "fin d'alerte.", qui, ChatFormatting.GRAY); else Bases.titre(l, this, n > 1 ? "Évacuation" : "Vigilance", n > 1 ? "Rejoignez la pièce centrale" : "Restez à l'abri, casque à portée de main", n > 1 ? 0xFF5548 : 0xFFC65A);
        dire(n == 0 ? nom + " : fin d'alerte, levée par " + qui + "." : nom + " : " + (n > 1 ? "évacuation ordonnée" : "vigilance demandée") + " par " + qui + ".", n == 0 ? "ok" : n > 1 ? "crit" : "warn");
    }
    private static void dire(String t, String k) { var s = fr.wecraft.rebirth.meridian.MeridianService.get(); if (s != null && s.link() != null) s.link().event("Colonie", t, k); }
    /** Ce que la console sait du Cœur. */
    com.google.gson.JsonObject resume() {
        var o = new com.google.gson.JsonObject(); o.addProperty("nom", nom); o.addProperty("jour", Math.max(1, jour)); o.addProperty("ouverte", ouverte); o.addProperty("par", par); o.addProperty("rayon", rayon()); o.addProperty("ess", essences); o.addProperty("alerte", alerte);
        fr.wecraft.rebirth.salle.Salle t = travail.isEmpty() ? null : fr.wecraft.rebirth.salle.Salle.de(travail); o.addProperty("travail", t == null ? "" : t.nom); o.addProperty("reste", reste); o.addProperty("total", total); return o;
    }
    /** Le panneau d'administration de la base : la console du bord, ouverte sur elle. */
    private void panneau(ServerPlayer p) {
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get(); var link = svc == null ? null : svc.link(); Mondes.Monde m = Mondes.de(p.serverLevel());
        if (link == null || !link.online()) { non(p, "Ordinateur de bord hors ligne."); return; } if (m == null) { non(p, "Le Cœur ne bat qu'à la surface d'une planète."); return; }
        java.util.UUID id = fr.wecraft.rebirth.identity.Identity.shipIdentity(p); if (id == null && !p.hasPermissions(2)) { non(p, "Aucune puce valide sur vous : accès refusé."); return; }
        link.requestConsoleUrl(id != null ? id : p.getUUID(), id != null ? fr.wecraft.rebirth.identity.Identity.shipName(p) : fr.wecraft.rebirth.meridian.MeridianService.displayName(p), null, false).whenComplete((url, err) -> p.server.execute(() -> {
            if (err != null) non(p, "Console indisponible."); else net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new fr.wecraft.rebirth.screen.ScreenPayloads.OpenComputer(worldPosition, url + "&base=" + m.id, "default", "overview", "", 0, 0));
        }));
    }
    private void annoncer(ServerLevel l, Mondes.Monde m) {
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) {
            p.connection.send(new ClientboundSetTitlesAnimationPacket(20, 120, 40)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("Colonie ouverte · " + m.planete + " · jour " + jour).withStyle(st -> st.withColor(ChatFormatting.AQUA).withFont(fr.wecraft.rebirth.RebirthMod.id("ui"))))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(nom).withStyle(st -> st.withColor(ChatFormatting.WHITE).withFont(fr.wecraft.rebirth.RebirthMod.id("ui_bold")))));
            p.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.8f, 0.8f);
        }
        var svc = fr.wecraft.rebirth.meridian.MeridianService.get(); if (svc != null && svc.link() != null) svc.link().event("Colonie", nom + " est ouverte sur " + m.planete + (par.isEmpty() ? "." : ", décrétée par " + par + "."), "ok");
        l.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 3, worldPosition.getZ() + 0.5, 300, 6, 3, 6, 0.12);
    }

    @Override
    public InteractionResult use(Player p) {
        if (level == null || level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack h = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (h.is(Items.NAME_TAG) && h.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) { nom = h.getHoverName().getString(); h.consume(1, p); setChanged(); p.sendSystemMessage(Component.literal("La colonie s'appelle désormais " + nom + ".").withStyle(ChatFormatting.AQUA)); return InteractionResult.CONSUME; }
        if (h.isEmpty() || !confier(p, h)) ouvrir((ServerPlayer) p);
        return InteractionResult.CONSUME;
    }
    /** Une essence en main : confiée au cœur, elle élargit le dôme. */
    private boolean confier(Player p, ItemStack h) {
        for (int i = 0; i < ESSENCES.size(); i++) {
            if (!h.is(net.minecraft.tags.ItemTags.create(fr.wecraft.rebirth.RebirthMod.id("essence/" + ESSENCES.get(i))))) continue;
            if ((essences & 1 << i) != 0) return false;
            essences |= 1 << i; h.consume(1, p); setChanged(); level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1f, 1.2f); if (level instanceof ServerLevel l) l.sendParticles(ParticleTypes.END_ROD, worldPosition.getX() + 0.5, worldPosition.getY() + 2.5, worldPosition.getZ() + 0.5, 80, 0.8, 0.8, 0.8, 0.1);
            p.displayClientMessage(Component.literal("Essence confiée au cœur : le dôme passe à " + rayon() + " blocs.").withStyle(ChatFormatting.AQUA), true); return true;
        }
        return false;
    }
    public void ouvrir(ServerPlayer p) { net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, new fr.wecraft.rebirth.security.SecurityPayloads.Open("colonie", worldPosition, etat(p).toString())); }
    private com.google.gson.JsonObject etat(ServerPlayer p) {
        var o = new com.google.gson.JsonObject(); Mondes.Monde m = Mondes.de(p.serverLevel()); var c = fr.wecraft.rebirth.salle.Chantiers.de(p.serverLevel()).a(worldPosition);
        o.addProperty("nom", nom.isEmpty() ? "Cœur de colonie" : nom); o.addProperty("monde", m == null ? "" : m.planete); o.addProperty("marche", running); o.addProperty("jour", Math.max(1, jour)); o.addProperty("gens", gens); o.addProperty("rayon", rayon()); o.addProperty("ess", essences);
        o.addProperty("ouverte", ouverte); o.addProperty("alerte", alerte); o.addProperty("par", par); o.addProperty("peut", CoeurItem.niveau(p) >= CoeurItem.NIVEAU); o.addProperty("travail", travail); o.addProperty("reste", reste); o.addProperty("total", total); o.addProperty("pose", c == null ? 100 : c.pourcent()); return o;
    }
    /** Gestes faits à l'écran du cœur. */
    public static void action(ServerPlayer p, BlockPos pos, com.google.gson.JsonObject o) {
        if (!(p.level().getBlockEntity(pos) instanceof Colonie c)) return; String v = o.has("v") ? o.get("v").getAsString() : "";
        switch (o.get("op").getAsString()) {
            case "col.voir" -> { }
            case "col.nom" -> { if (CoeurItem.niveau(p) < CoeurItem.NIVEAU) { non(p, "Il faut un accès de niveau " + CoeurItem.NIVEAU + "."); break; } c.nommer(v); }
            case "col.ouvrir" -> {
                if (CoeurItem.niveau(p) < CoeurItem.NIVEAU) { non(p, "Seul un officier de niveau " + CoeurItem.NIVEAU + " ou plus peut le décréter."); break; }
                Mondes.Monde m = Mondes.de(p.serverLevel()); if (m == null || !c.running) { non(p, "Le Cœur ne bat qu'à la surface d'une planète."); break; }
                String e = c.declarer(p.serverLevel(), fr.wecraft.rebirth.identity.Identity.shipName(p)); if (e != null) non(p, e);
            }
            case "col.panneau" -> { c.panneau(p); return; }
            case "col.faire" -> {
                if (!Couts.tous().containsKey(v)) break; if (c.reste > 0) { non(p, "Le Cœur fabrique déjà un module."); break; } if (!Couts.assez(p, v)) { non(p, "Il manque des ressources."); break; }
                Couts.prendre(p, v); c.travail = v; c.total = c.reste = p.isCreative() ? 40 : Couts.duree(v); c.gratuit = p.isCreative(); c.setChanged(); p.level().playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.4f);
            }
            default -> { return; }
        }
        c.ouvrir(p);
    }
    private static void non(ServerPlayer p, String s) { p.displayClientMessage(Component.literal(s).withStyle(ChatFormatting.RED), true); }
    private boolean gratuit;
    /** Le module fini sort devant le cœur, et n'y disparaît pas. */
    private void livrer(ServerLevel l) {
        String m = travail; travail = ""; total = 0; setChanged(); if (!Couts.tous().containsKey(m)) return; poser(l, fr.wecraft.rebirth.registry.ModItems.module(m).getDefaultInstance());
        l.playSound(null, worldPosition, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7f, 1.3f); fr.wecraft.rebirth.salle.Salle s = fr.wecraft.rebirth.salle.Salle.de(m);
        for (ServerPlayer p : l.players()) if (p.blockPosition().distSqr(worldPosition) < 24 * 24) p.displayClientMessage(Component.literal("Module prêt : " + (s == null ? m : s.nom) + ".").withStyle(ChatFormatting.AQUA), true);
    }
    private void poser(ServerLevel l, ItemStack st) { BlockPos f = at(0, 0, 1); var e = new net.minecraft.world.entity.item.ItemEntity(l, f.getX() + 0.5, f.getY() + 0.6, f.getZ() + 0.5, st, 0, 0.12, 0); e.setUnlimitedLifetime(); l.addFreshEntity(e); }
    @Override
    protected void info(List<Component> l) {
        if (!running) { l.add(Component.literal("La graine dort. Posez-la sur une planète : elle ne s'ouvre pas à bord.").withStyle(ChatFormatting.GRAY)); return; }
        l.add(Component.literal(nom + " · fondée le jour " + jour + " · " + gens + (gens > 1 ? " habitants présents" : " habitant présent")));
        l.add(Component.literal("Dôme de " + rayon() + " blocs : l'air y est bon, la loi du monde s'arrête à sa limite.").withStyle(ChatFormatting.GRAY));
        l.add(Component.literal("Une étiquette nommée lui donne un nom.").withStyle(ChatFormatting.DARK_GRAY));
    }
    @Override protected void removed() { super.removed(); if (level != null) { var z = ZONES.get(level.dimension()); if (z != null) z.remove(worldPosition); }
        if (!(level instanceof ServerLevel l)) return; Mondes.Monde m = Mondes.de(l); if (m != null) fr.wecraft.rebirth.nav.Navigation.colonie(m.id, null);
        if (reste > 0 && !gratuit) for (var e : Couts.de(travail).entrySet()) for (int n = e.getValue(); n > 0; n -= e.getKey().getDefaultMaxStackSize()) poser(l, new ItemStack(e.getKey(), Math.min(n, e.getKey().getDefaultMaxStackSize())));
        reste = 0;
    }
    @Override protected void saveAdditional(CompoundTag t, HolderLookup.Provider r) { super.saveAdditional(t, r); t.putString("nom", nom); t.putLong("jour", jour); t.putBoolean("ouverte", ouverte); t.putString("par", par); t.putInt("essences", essences); t.putString("travail", travail); t.putInt("reste", reste); t.putInt("total", total); t.putBoolean("gratuit", gratuit); t.putInt("alerte", alerte); }
    @Override protected void loadAdditional(CompoundTag t, HolderLookup.Provider r) { super.loadAdditional(t, r); nom = t.getString("nom"); alerte = t.getInt("alerte"); jour = t.contains("jour") ? t.getLong("jour") : -1; ouverte = t.contains("ouverte") ? t.getBoolean("ouverte") : jour > 0; par = t.getString("par"); essences = t.getInt("essences"); travail = t.getString("travail"); reste = t.getInt("reste"); total = t.getInt("total"); gratuit = t.getBoolean("gratuit"); }
}

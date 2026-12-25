package fr.wecraft.rebirth.monde;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import fr.wecraft.rebirth.identity.ShipAi;
import fr.wecraft.rebirth.item.EvaSuitItem;
import fr.wecraft.rebirth.suit.Suit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Les petits qu'on apprivoise. On les nourrit de ce qu'ils aiment, ils choisissent quelqu'un et montent sur son épaule. Là, ils vivent :
 * ils s'endorment, se dressent, se blottissent, et sentent le danger du lieu avant les machines. On en garde jusqu'à huit ; un seul sort à la fois,
 * les autres attendent dans l'inventaire (clé « repos »). L'ordinateur de bord, lui, projette l'espèce de son choix en hologramme (clé « holo »).
 */
public final class Compagnon {
    private Compagnon() {}
    public static final String TAG = "rebirth_compagnon";
    private static final Map<UUID, Integer> HUMEUR = new HashMap<>();
    private static final Map<UUID, BlockPos> LUEUR = new HashMap<>();

    public static final int MAX = 8;
    static CompoundTag fiche(Player p) { return p.getPersistentData().getCompound(TAG); }
    public static boolean en(Player p) { return !fiche(p).getString("espece").isEmpty(); }
    public static boolean epaule(Player p) { return en(p) && fiche(p).getBoolean("epaule"); }
    static int pacte(Player p) { CompoundTag f = fiche(p); return f.getBoolean("epaule") ? -1 : f.getInt("pacte"); }
    private static Mondes.Espece espece(Player p) { return Mondes.ESPECES.get(fiche(p).getString("espece")); }
    static boolean aime(Mondes.Espece e, ItemStack s) { return !e.ami.isEmpty() && !s.isEmpty() && BuiltInRegistries.ITEM.getKey(s.getItem()).toString().equals(e.ami); }

    /** Main tendue vers un petit : on le nourrit, on l'adopte, on le reprend sur l'épaule. */
    static void toucher(ServerPlayer p, Bete b) {
        ItemStack s = p.getMainHandItem(); Mondes.Espece e = b.espece();
        if (p.getUUID().equals(b.maitre())) { b.discard(); monter(p, true); return; }
        if (b.maitre() != null) { Lois.info(p, "Il a déjà choisi quelqu'un."); return; }
        if (!aime(e, s)) { Lois.info(p, "Tendez-lui " + fr.wecraft.rebirth.util.Noms.de(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(e.ami)).getDescription()).toLowerCase(java.util.Locale.ROOT) + ", sans courir."); return; }
        if (total(p) >= MAX) { Lois.info(p, "Vous veillez déjà sur " + MAX + " petits. Rendez-en un à son monde d'abord."); return; }
        s.consume(1, p); ServerLevel l = p.serverLevel(); l.playSound(null, b, SoundEvents.FOX_EAT, SoundSource.NEUTRAL, 0.8f, 1.5f);
        if (!p.isCreative() && b.getRandom().nextInt(3) != 0) { l.sendParticles(ParticleTypes.HAPPY_VILLAGER, b.getX(), b.getY() + 0.5, b.getZ(), 6, 0.3, 0.3, 0.3, 0); return; }
        ranger(p, false); CompoundTag f = fiche(p); f.putString("espece", e.id); f.putString("nom", b.hasCustomName() ? b.getCustomName().getString() : ""); f.putBoolean("epaule", true); f.putLong("depuis", l.getServer().overworld().getGameTime()); p.getPersistentData().put(TAG, f);
        l.sendParticles(ParticleTypes.HEART, b.getX(), b.getY() + 0.6, b.getZ(), 9, 0.35, 0.35, 0.35, 0); b.discard(); monter(p, false);
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal(e.nom + " vous a choisi. Il voyage sur votre épaule ; un sifflet le pose ou le rappelle, et votre inventaire garde tous vos compagnons.").withStyle(net.minecraft.ChatFormatting.AQUA));
    }
    private static String nom(Player p) { CompoundTag f = fiche(p); return f.getString("nom").isEmpty() ? "Votre " + Mondes.ESPECES.get(f.getString("espece")).nom.toLowerCase(java.util.Locale.ROOT) : f.getString("nom"); }

    private static void monter(ServerPlayer p, boolean bruit) {
        CompoundTag f = fiche(p); f.putBoolean("epaule", true); f.putInt("pacte", f.getInt("pacte") + 1); p.getPersistentData().put(TAG, f); HUMEUR.put(p.getUUID(), 2);
        if (bruit) p.playNotifySound(SoundEvents.FOX_AMBIENT, SoundSource.NEUTRAL, 0.5f, 1.9f); envoyer(p);
    }
    /** Le sifflet : il descend, ou il revient d'où qu'il soit. */
    public static void siffler(ServerPlayer p) {
        if (!en(p)) { Lois.info(p, "Personne ne répond. Nourrissez d'abord un petit des mondes vivants."); return; }
        if (!epaule(p)) { monter(p, true); Lois.info(p, nom(p) + " revient sur votre épaule."); return; }   // l'ancien corps, s'il en reste un, s'efface de lui-même
        CompoundTag f = fiche(p); f.putBoolean("epaule", false); f.putInt("pacte", f.getInt("pacte") + 1); p.getPersistentData().put(TAG, f);
        Vec3 d = p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.2); Bete b = Bete.naitre(p.serverLevel(), f.getString("espece"), p.position().add(d).add(0, 0.3, 0));
        if (b == null) { monter(p, false); return; }
        b.lier(p.getUUID(), f.getInt("pacte")); if (!f.getString("nom").isEmpty()) b.setCustomName(net.minecraft.network.chat.Component.literal(f.getString("nom")));
        envoyer(p); Lois.info(p, nom(p) + " descend.");
    }
    /** Un petit posé à terre meurt : on ne remonte pas un mort sur son épaule. */
    static void perdu(ServerLevel l, Bete b) {
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(b.maitre()); if (p == null || pacte(p) != b.pacte()) return;
        p.sendSystemMessage(net.minecraft.network.chat.Component.literal(nom(p) + " n'a pas survécu.").withStyle(net.minecraft.ChatFormatting.RED)); retirer(p); envoyer(p);
    }

    /* ==================================================== plusieurs petits, un seul dehors */
    private static net.minecraft.nbt.ListTag repos(CompoundTag f) { return f.getList("repos", net.minecraft.nbt.Tag.TAG_COMPOUND); }
    static int total(Player p) { return repos(fiche(p)).size() + (en(p) ? 1 : 0); }
    /** Oublie celui qui est dehors ; les autres et l'hologramme restent. */
    private static void retirer(ServerPlayer p) {
        CompoundTag f = fiche(p); int n = f.getInt("pacte") + 1; for (String k : new String[]{"espece", "nom", "epaule", "depuis"}) f.remove(k); f.putInt("pacte", n); p.getPersistentData().put(TAG, f); HUMEUR.remove(p.getUUID()); eteindre(p);
    }
    /** Celui qui est dehors rentre se reposer avec les autres. S'il était au sol, son corps s'efface de lui-même : le pacte a changé. */
    private static void ranger(ServerPlayer p, boolean dire) {
        if (!en(p)) return; CompoundTag f = fiche(p), q = new CompoundTag(); q.putString("espece", f.getString("espece")); q.putString("nom", f.getString("nom")); q.putLong("depuis", f.getLong("depuis"));
        if (dire) Lois.info(p, nom(p) + " va se reposer."); var l = repos(f); l.add(q); f.put("repos", l); p.getPersistentData().put(TAG, f); retirer(p); envoyer(p);
    }
    private static void equiper(ServerPlayer p, int i) {
        CompoundTag f = fiche(p); var l = repos(f); if (i < 0 || i >= l.size()) return; CompoundTag q = l.getCompound(i); l.remove(i); f.put("repos", l); p.getPersistentData().put(TAG, f);
        ranger(p, false); f = fiche(p); f.putString("espece", q.getString("espece")); f.putString("nom", q.getString("nom")); f.putLong("depuis", q.getLong("depuis")); p.getPersistentData().put(TAG, f); monter(p, true); Lois.info(p, nom(p) + " monte sur votre épaule.");
    }
    private static String propre(String s) { s = s.replaceAll("[\\p{Cntrl}§]", "").trim(); return s.length() > 24 ? s.substring(0, 24) : s; }
    /** Demande de l'écran : i vaut −1 pour celui qui est dehors, sinon son rang au repos. */
    public static void agir(ServerPlayer p, MondePayloads.Compagnie a) {
        CompoundTag f = fiche(p); var l = repos(f);
        switch (a.k()) {
            case "equiper" -> equiper(p, a.i());
            case "ranger" -> ranger(p, true);
            case "siffler" -> siffler(p);
            case "renommer" -> {
                String n = propre(a.s()); if (a.i() < 0) { if (!en(p)) return; f.putString("nom", n); p.getPersistentData().put(TAG, f); for (Bete b : p.serverLevel().getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(96), q -> p.getUUID().equals(q.maitre()))) b.setCustomName(n.isEmpty() ? null : net.minecraft.network.chat.Component.literal(n)); }
                else if (a.i() < l.size()) { l.getCompound(a.i()).putString("nom", n); f.put("repos", l); p.getPersistentData().put(TAG, f); }
            }
            case "liberer" -> {
                String e; if (a.i() < 0) { if (!en(p)) return; e = f.getString("espece"); retirer(p); envoyer(p); } else { if (a.i() >= l.size()) return; e = l.getCompound(a.i()).getString("espece"); l.remove(a.i()); f.put("repos", l); p.getPersistentData().put(TAG, f); }
                Bete b = Bete.naitre(p.serverLevel(), e, p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.4)).add(0, 0.2, 0)); if (b != null) p.serverLevel().sendParticles(ParticleTypes.HEART, b.getX(), b.getY() + 0.6, b.getZ(), 5, 0.3, 0.3, 0.3, 0); Lois.info(p, "Il vous regarde une dernière fois, puis reprend sa route.");
            }
            case "holo" -> { if (!ShipAi.is(p) || !a.s().isEmpty() && !Mondes.ESPECES.containsKey(a.s())) return; f.putString("holo", a.s()); p.getPersistentData().put(TAG, f); envoyer(p); p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5f, 1.4f); }
            default -> {}
        }
        montrer(p);
    }
    /** Tout ce que l'écran affiche : celui de dehors, ceux qui se reposent, et l'hologramme pour l'ordinateur de bord. */
    static void montrer(ServerPlayer p) {
        CompoundTag f = fiche(p).copy(); f.putBoolean("ia", ShipAi.is(p)); f.putLong("maintenant", p.server.overworld().getGameTime()); PacketDistributor.sendToPlayer(p, new MondePayloads.Menagerie(f));
    }
    /** Essais : trois petits, dont un nommé, sur l'épaule. */
    public static void essai(ServerPlayer p) {
        CompoundTag f = new CompoundTag(); var l = new net.minecraft.nbt.ListTag(); for (String e : new String[]{"poulpe_de_poche", "rainette_lotus", "heliote"}) { CompoundTag q = new CompoundTag(); q.putString("espece", e); q.putString("nom", e.equals("heliote") ? "Safran" : ""); l.add(q); }
        f.put("repos", l); f.putString("espece", "lumignon"); f.putString("nom", "Mèche"); f.putBoolean("epaule", true); f.putInt("pacte", 3); p.getPersistentData().put(TAG, f);
        agir(p, new MondePayloads.Compagnie("equiper", 0, "")); agir(p, new MondePayloads.Compagnie("renommer", -1, "Encre")); CompoundTag q = fiche(p);
        boolean bon = q.getString("espece").equals("poulpe_de_poche") && q.getString("nom").equals("Encre") && repos(q).size() == 3 && epaule(p); if (bon) fr.wecraft.rebirth.RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK compagnons {}", q); else fr.wecraft.rebirth.RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL compagnons {}", q);
    }
    private static String holo(Player p) { return p instanceof ServerPlayer s && ShipAi.is(s) ? fiche(p).getString("holo") : ""; }

    /* ==================================================== ce que les autres voient */
    static MondePayloads.Epaule etat(Player p) { String h = holo(p); return new MondePayloads.Epaule(p.getId(), !h.isEmpty() ? h : epaule(p) ? fiche(p).getString("espece") : "", HUMEUR.getOrDefault(p.getUUID(), 0), !h.isEmpty()); }
    static void envoyer(ServerPlayer p) { PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, etat(p)); }
    @SubscribeEvent public static void onTrack(PlayerEvent.StartTracking e) { if (e.getTarget() instanceof ServerPlayer o && e.getEntity() instanceof ServerPlayer moi && !etat(o).espece().isEmpty()) PacketDistributor.sendToPlayer(moi, etat(o)); }
    @SubscribeEvent public static void onClone(PlayerEvent.Clone e) { if (e.getOriginal().getPersistentData().contains(TAG)) e.getEntity().getPersistentData().put(TAG, e.getOriginal().getPersistentData().getCompound(TAG).copy()); }
    @SubscribeEvent public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { if (e.getEntity() instanceof ServerPlayer p) { envoyer(p); montrer(p); } }
    @SubscribeEvent public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) { if (e.getEntity() instanceof ServerPlayer p) envoyer(p); }
    @SubscribeEvent public static void onDim(PlayerEvent.PlayerChangedDimensionEvent e) { if (e.getEntity() instanceof ServerPlayer p) { eteindre(p); envoyer(p); } }
    @SubscribeEvent public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { if (e.getEntity() instanceof ServerPlayer p) { eteindre(p); HUMEUR.remove(p.getUUID()); } }
    @SubscribeEvent public static void onStop(ServerStoppingEvent e) { for (ServerPlayer p : e.getServer().getPlayerList().getPlayers()) eteindre(p); HUMEUR.clear(); }
    @SubscribeEvent public static void onChat(ServerChatEvent e) { LoisNeuves.entendre(e.getPlayer().getUUID()); }

    /* ==================================================== sa vie sur l'épaule */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (p.tickCount % 100 == 0 && !holo(p).isEmpty()) { int h = p.level().getGameTime() % 1200 < 100 ? 2 : 0; if (h != HUMEUR.getOrDefault(p.getUUID(), 0)) { HUMEUR.put(p.getUUID(), h); envoyer(p); } }
        if (!epaule(p) || !holo(p).isEmpty()) return;
        if (p.tickCount % 4 == 0) lueur(p);
        if (p.fallDistance > 5 && !p.onGround() && !p.getAbilities().flying && fiche(p).getString("espece").equals("luminelle") && !p.hasEffect(net.minecraft.world.effect.MobEffects.SLOW_FALLING)) {   // la luminelle déplie ses quatre ailes et le retient
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 100, 0, true, false, true)); p.serverLevel().playSound(null, p, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8f, 1.5f); p.serverLevel().sendParticles(ParticleTypes.GLOW, p.getX(), p.getY() + 1.6, p.getZ(), 14, 0.5, 0.3, 0.5, 0.02); Lois.info(p, nom(p) + " vous retient."); HUMEUR.put(p.getUUID(), 2); envoyer(p);
        }
        if (p.tickCount % 10 != 0) return;
        String a = danger(p); int h = a != null ? 1 : p.isSleeping() || p.level().getGameTime() % 6000 > 4800 && p.getDeltaMovement().horizontalDistanceSqr() < 1e-3 ? 3 : p.isSprinting() ? 0 : p.level().getGameTime() % 900 < 80 ? 2 : 0, old = HUMEUR.getOrDefault(p.getUUID(), 0);
        if (h == old) return;
        HUMEUR.put(p.getUUID(), h); envoyer(p);
        if (h == 1) { Lois.info(p, nom(p) + " " + a); p.serverLevel().playSound(null, p, SoundEvents.FOX_SCREECH, SoundSource.NEUTRAL, 0.35f, 2f); if (fiche(p).getString("espece").equals("faux_bourdon")) Lois.repit(p); }
        else if (h == 2 && p.getRandom().nextInt(3) == 0) p.serverLevel().playSound(null, p, SoundEvents.FOX_AMBIENT, SoundSource.NEUTRAL, 0.25f, 1.9f);
    }

    /** Ce qui l'inquiète, dit en une phrase ; null : rien. Chacun a son sens, et tous sentent une bête qui chasse. */
    private static String danger(ServerPlayer p) {
        if (Lois.exempt(p)) return null; ServerLevel l = p.serverLevel(); long t = l.getGameTime(); String loi = Mondes.loi(l), id = fiche(p).getString("espece"); BlockPos b = p.blockPosition();
        switch (id) {
            case "heliote" -> { if (loi.equals("terminateur") && (Mondes.cycle(loi).avant(t) < 800)) return "referme sa collerette : l'étoile va se mettre en colère."; }
            case "petit_chapelier" -> { if (Mondes.proche(l, b, 4, "vesse") != null) return "s'enfonce sous son chapeau : une vesse, tout près."; }
            case "noctule_de_verre" -> { if (bete(l, p, 30, "traqueur_d_ombre")) return "crie : il y a quelque chose dans le noir."; }
            case "poulpe_de_poche" -> { double o = EvaSuitItem.fraction(p); if (o >= 0 && o < 0.3 || p.getAirSupply() < p.getMaxAirSupply() / 2) return "devient tout blanc : votre air s'épuise."; }
            case "rainette_lotus" -> { if (loi.equals("tapis") && Lois.etat(p).j > 0.4) return "coasse : ce tapis va céder."; }
            case "fouine_des_dunes" -> { if (bete(l, p, 26, "nageur_des_dunes")) return "se dresse : ça nage sous la dune."; }
            case "faux_bourdon" -> { if (loi.equals("ruche") && Lois.etat(p).saisi > 0) return "bourdonne à leur place : dix secondes de plus."; }
            case "oreillard" -> { if (bete(l, p, 100, "ecouteur") && l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(40), q -> q.espece().id.equals("ecouteur")).size() > 0) return "se blottit contre vous : l'Écouteur est là."; }
            default -> {}
        }
        if (!l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(28), q -> q.humeur() == 2 && q.maitre() == null).isEmpty()) return "se cache derrière votre nuque : on vous chasse.";
        if (!l.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, p.getBoundingBox().inflate(14), q -> q.isAlive()).isEmpty()) return "gronde tout bas.";
        return null;
    }
    private static boolean bete(ServerLevel l, ServerPlayer p, double r, String id) { return !l.getEntitiesOfClass(Bete.class, p.getBoundingBox().inflate(r), q -> q.espece().id.equals(id)).isEmpty(); }

    /** La lampe du lumignon éclaire vraiment, tant que rien ne l'inquiète. */
    private static void lueur(ServerPlayer p) {
        boolean on = fiche(p).getString("espece").equals("lumignon") && HUMEUR.getOrDefault(p.getUUID(), 0) != 1 && !Suit.lampOn(p); BlockPos old = LUEUR.get(p.getUUID()), q = BlockPos.containing(p.getEyePosition().add(0, 0.6, 0));
        if (on && q.equals(old)) return; eteindre(p); if (!on) return;
        BlockState s = p.level().getBlockState(q); if (!s.isAir()) return;
        p.level().setBlock(q, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11), 2 | 16); LUEUR.put(p.getUUID(), q.immutable());
    }
    private static void eteindre(ServerPlayer p) { BlockPos q = LUEUR.remove(p.getUUID()); if (q != null && p.level().getBlockState(q).is(Blocks.LIGHT)) p.level().setBlock(q, Blocks.AIR.defaultBlockState(), 2 | 16); }

    /** Essai sans joueur : chaque petit a une nourriture qui existe et un corps. */
    static String selfTest() { int n = 0; for (Mondes.Espece e : Mondes.ESPECES.values()) if (e.petit) { n++; if (!BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(e.ami))) return "nourriture inconnue : " + e.id; } return n < 9 ? "petits : " + n : null; }
}

package fr.wecraft.rebirth.fire;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.identity.Identity;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.power.PowerNode;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * La vie d'un incendie à bord, du départ à l'extinction. {@link ShipFires} s'occupe des flammes elles-mêmes.
 *
 * <pre>
 *   départ    main d'un joueur, flamme nue près de ce qui brûle, tir, explosion ; ou court-circuit (réacteur trop abîmé, orga)
 *   détection détecteur incendie de la pièce, tout de suite ; sinon les bouches d'aération sentent la fumée au bout de quelques secondes
 *   alerte    l'équipage est prévenu : quelle pièce, et rien d'autre ne se passe tout seul
 *   extinction lancée par quelqu'un (console, « État du vaisseau », diffuseur) : l'azote remplace l'air de la pièce ; ou extincteur
 * </pre>
 */
public final class Incendies {
    private Incendies() {}

    private static final class Feu {
        int secondes, foyers, calme;
        boolean connu, noye;
        ServerLevel level;
    }
    private static final Map<Compartment, Feu> FEUX = new HashMap<>();
    /** Pièces dont le feu vient d'un court-circuit : la lumière y grésille avant l'alerte, et l'alerte le dit. */
    private static final Set<Compartment> COURTS = new HashSet<>();
    /** Feu détecté dans cette pièce ? */
    public static boolean connu(Compartment c) { Feu f = FEUX.get(c); return f != null && f.connu && f.calme == 0; }
    /** Court-circuit en cours, encore ignoré de l'équipage ? */
    public static boolean couve(Compartment c) { if (!COURTS.contains(c)) return false; Feu f = FEUX.get(c); return f == null || !f.connu; }
    /** Seconde de jeu du dernier feu parti du réacteur. */
    private static long dernier = -1;
    /** Durée d'une extinction (ticks). Elle s'arrête d'elle-même quelques secondes après la dernière flamme. */
    public static final int NOYER = 20 * 60;

    /* ============================================================ lieux */

    /** Nom affiché d'une pièce : celui de la console si elle est nommée. */
    public static String nom(ServerLevel l, Compartment c) {
        BlockPos p = null;
        for (long v : c.positions()) { p = BlockPos.of(v); break; }
        if (p == null) return "pièce inconnue";
        try {
            String id = fr.wecraft.rebirth.power.ShipPlace.of(l, p).room();
            for (var e : fr.wecraft.rebirth.chip.ChipData.arr(fr.wecraft.rebirth.chip.ChipData.get(), "rooms")) {
                JsonObject r = e.getAsJsonObject();
                if (id.equals(fr.wecraft.rebirth.chip.ChipData.str(r, "id", ""))) return fr.wecraft.rebirth.chip.ChipData.str(r, "n", id);
            }
            return id;
        } catch (RuntimeException ex) { return "pièce inconnue"; }
    }
    /** Identifiant stable d'une pièce le temps d'une partie : dimension et une de ses cases. */
    private static String cle(ServerLevel l, Compartment c) {
        long m = Long.MAX_VALUE; for (long v : c.positions()) m = Math.min(m, v);
        return l.dimension().location() + "|" + m;
    }
    /** Le lieu fait-il partie du vaisseau : une pièce close, dans la dimension où il se trouve. */
    @Nullable private static Compartment aBord(ServerLevel l, BlockPos p) {
        if (!l.dimension().location().toString().equals(RebirthConfig.SPACE_DIMENSION.get())) return null;
        CompartmentManager cm = CompartmentManager.get(l);
        Compartment c = cm.at(p);
        if (c == null) c = cm.at(p.above());
        return c != null && c.status() == Compartment.Status.SEALED ? c : null;
    }
    private static boolean bouche(ServerLevel l, Compartment c) {
        for (long v : c.vents()) if (l.isLoaded(BlockPos.of(v)) && l.getBlockEntity(BlockPos.of(v)) instanceof VentBlockEntity vb && !vb.isGrille()) return true;
        return false;
    }

    /* ============================================================ départs */

    /** Un feu part près d'ici. {@code qui} et {@code cause} : gardés pour le staff et le journal, l'équipage devra enquêter. */
    public static boolean depart(ServerLevel l, BlockPos pres, int foyers, @Nullable ServerPlayer qui, String cause) {
        Compartment c = aBord(l, pres);
        if (c == null) return false;
        RandomSource r = l.getRandom(); int n = 0;
        for (int t = 0; t < 60 && n < foyers; t++) {
            BlockPos p = t == 0 ? pres : pres.offset(r.nextInt(5) - 2, r.nextInt(3) - 1, r.nextInt(5) - 2);
            for (int k = 0; k < 12 && l.isEmptyBlock(p.below()); k++) p = p.below();
            if (CompartmentManager.get(l).at(p) == c && !fr.wecraft.rebirth.zone.Protected.at(l, p.below()) && ShipFires.tryIgnite(l, p)) n++;
        }
        if (n > 0) noter(l, c, qui, cause);
        return n > 0;
    }
    private static void noter(ServerLevel l, Compartment c, @Nullable ServerPlayer qui, String cause) {
        String t = "Départ de feu, " + nom(l, c) + " : " + cause + (qui == null ? "" : " (" + Identity.shipName(qui) + ", " + qui.getGameProfile().getName() + ")") + ".";
        fr.wecraft.rebirth.RebirthMod.LOGGER.info("[incendie] {}", t);
        for (ServerPlayer p : l.getServer().getPlayerList().getPlayers()) if (fr.wecraft.rebirth.staff.Staff.can(p, "tickets"))
            p.sendSystemMessage(Component.literal("[STAFF] ").withStyle(ChatFormatting.LIGHT_PURPLE).append(Component.literal(t).withStyle(ChatFormatting.GRAY)));
    }
    /** Accident : tiré au sort, réglable et débrayable dans la configuration. */
    private static boolean malchance(ServerLevel l, double chance) { return RebirthConfig.FEU_ACCIDENTS.get() && l.getRandom().nextDouble() < chance * RebirthConfig.FEU_CHANCE.get(); }
    private static void courtCircuit(ServerLevel l, BlockPos p) {
        Vec3 c = Vec3.atCenterOf(p);
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 40, .4, .4, .4, .5); l.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 10, .3, .3, .3, .02);
        l.playSound(null, p, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, .7f, 1.7f);
    }
    /** Cet appareil est-il branché et sous tension ? */
    private static boolean sousTension(ServerLevel l, BlockPos p) {
        BlockState s = l.getBlockState(p);
        if (!s.is(PowerGrid.APPLIANCES) && !(l.getBlockEntity(p) instanceof PowerNode)) return false;
        if (l.getBlockEntity(p) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity || l.getBlockEntity(p) instanceof VentBlockEntity) return false;
        PowerGrid.Served v = PowerGrid.get(l.getServer()).served(l, p);
        return v != null && v.fraction() > 0.5;
    }

    /** Pièce au hasard du vaisseau où un feu peut prendre. */
    @Nullable public static Compartment auHasard(ServerLevel l) {
        List<Compartment> k = new ArrayList<>();
        for (Compartment c : CompartmentManager.get(l).all()) if (c.status() == Compartment.Status.SEALED && c.volume() >= 12 && ShipFires.canBurn(l, c) && !fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity.auVide(l, c)) k.add(c);
        return k.isEmpty() ? null : k.get(l.getRandom().nextInt(k.size()));
    }
    /** Feu sans auteur : un court-circuit, à côté d'un appareil ou d'un éclairage de la pièce s'il y en a un. */
    public static boolean electrique(ServerLevel l, Compartment c, int foyers, String cause) {
        RandomSource r = l.getRandom(); BlockPos appareil = null, devant = null; int vus = 0, n = 0;
        for (long v : c.positions()) {
            if (n++ > 6000) break; BlockPos p = BlockPos.of(v);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d); BlockState b = l.getBlockState(q);
                if ((b.hasProperty(fr.wecraft.rebirth.chip.ShipLightBlock.AMBIANCE) || sousTension(l, q)) && r.nextInt(++vus) == 0) { appareil = q; devant = p; }
            }
        }
        COURTS.add(c);
        String quoi = appareil == null ? "câblage" : l.getBlockState(appareil).getBlock().getName().getString();
        boolean ok = false;
        if (appareil != null) { courtCircuit(l, appareil); ok = depart(l, devant, foyers, null, "court-circuit, " + quoi + " (" + cause + ")"); }
        if (!ok && ShipFires.ignite(l, c, foyers) > 0) { ok = true; noter(l, c, null, "court-circuit (" + cause + ")"); }
        if (!ok) COURTS.remove(c);
        return ok;
    }

    /** Feu dans une pièce au hasard. Renvoie son nom, ou null si aucune ne convient. */
    @Nullable public static String hasard(MinecraftServer s, int foyers, String cause) {
        ServerLevel l = fr.wecraft.rebirth.nav.Navigation.spaceLevel(s); if (l == null) return null;
        for (int i = 0; i < 6; i++) { Compartment c = auHasard(l); if (c != null && electrique(l, c, foyers, cause)) return nom(l, c); }
        return null;
    }

    /** Réacteur trop abîmé : des feux partent quelque part à bord, d'autant plus souvent qu'il est mal en point. */
    private static void reacteur(MinecraftServer s) {
        ShipStores st = ShipStores.get(s); double seuil = RebirthConfig.FEU_ETAT.get();
        if (!st.temps() || seuil <= 0 || st.reacteur >= seuil || !FEUX.isEmpty() || !fr.wecraft.rebirth.giant.Machines.Fusion.enMarche(s)) return;
        double n = RebirthConfig.FEU_MINUTES.get() * 60;
        if (dernier > st.joue()) dernier = -1;
        if (dernier < 0) { dernier = st.joue() - (long) (n / 2); return; }
        if (st.joue() - dernier < n) return;
        if (s.overworld().random.nextDouble() >= (0.5 + 1.5 * (1 - st.reacteur / seuil)) / n) return;
        dernier = st.joue();
        hasard(s, 2, "surtension du réacteur abîmé");
    }

    /* ============================================================ flammes nues, tirs, explosions */

    /** Flammes nues posées ou allumées à bord : secondes passées près de quelque chose qui brûle. */
    private static final Map<String, int[]> FLAMMES = new HashMap<>();
    /** Au bout de ce temps ça fume, puis le risque se joue une fois par minute. */
    private static final int CHAUFFE = 60;

    private static boolean quelquun(ServerLevel l, BlockPos p, double r) { return !l.getEntitiesOfClass(ServerPlayer.class, new AABB(p).inflate(r), q -> !q.isSpectator()).isEmpty(); }

    private static boolean flamme(BlockState b) {
        return (b.is(BlockTags.CANDLES) || b.is(BlockTags.CANDLE_CAKES) || b.is(BlockTags.CAMPFIRES)) && b.hasProperty(BlockStateProperties.LIT) && b.getValue(BlockStateProperties.LIT)
                || b.is(Blocks.TORCH) || b.is(Blocks.WALL_TORCH) || b.is(Blocks.SOUL_TORCH) || b.is(Blocks.SOUL_WALL_TORCH);
    }
    /** Tissu, papier, feuillage, bois : ce qui prend feu au contact d'une flamme. */
    private static boolean brule(ServerLevel l, BlockPos q) {
        BlockState b = l.getBlockState(q);
        return b.is(BlockTags.WOOL) || b.is(BlockTags.WOOL_CARPETS) || b.is(BlockTags.BEDS) || b.is(BlockTags.LEAVES) || b.is(Blocks.BOOKSHELF) || b.is(BlockTags.BANNERS) || b.isFlammable(l, q, Direction.UP);
    }
    private static boolean combustible(ServerLevel l, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 2, 1))) if (!q.equals(p) && brule(l, q)) return true;
        return false;
    }
    private static void flammes(MinecraftServer s) {
        FLAMMES.entrySet().removeIf(en -> {
            ServerLevel l = PowerGrid.levelAt(s, en.getKey()); BlockPos p = PowerGrid.posAt(en.getKey());
            if (l == null || !l.isLoaded(p) || !flamme(l.getBlockState(p))) return true;
            if (!combustible(l, p)) { en.getValue()[0] = 0; return false; }
            int t = en.getValue()[0] += 5;
            if (t < CHAUFFE) return false;
            l.sendParticles(ParticleTypes.SMOKE, p.getX() + .5, p.getY() + .9, p.getZ() + .5, 5, .25, .1, .25, .01);   // ça roussit : on peut encore l'éteindre
            if (t % 60 != 0) return false;
            boolean camp = l.getBlockState(p).is(BlockTags.CAMPFIRES);
            if (!malchance(l, (camp ? .16 : .08) * (quelquun(l, p, 9) ? .6 : 1.5))) return false;
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 2, 1))) if (!q.equals(p) && brule(l, q) && depart(l, q.above().immutable(), 1, null, "flamme nue près de " + l.getBlockState(q).getBlock().getName().getString())) return true;
            depart(l, p.relative(Direction.Plane.HORIZONTAL.getRandomDirection(l.getRandom())), 1, null, "flamme nue"); return true;
        });
    }

    /** Feu posé à bord (briquet, boule de feu) : un vrai incendie de vaisseau. Bougies et feux de camp : à surveiller. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPoser(BlockEvent.EntityPlaceEvent e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel l)) return;
        BlockPos p = e.getPos().immutable(); BlockState b = e.getPlacedBlock();
        if (b.getBlock() instanceof BaseFireBlock) {
            if (aBord(l, p) == null) return;
            ServerPlayer q = e.getEntity() instanceof ServerPlayer sp ? sp : null;
            l.getServer().tell(new net.minecraft.server.TickTask(l.getServer().getTickCount(), () -> {
                if (!(l.getBlockState(p).getBlock() instanceof BaseFireBlock) || l.getBlockState(p).is(fr.wecraft.rebirth.registry.ModBlocks.SHIP_FIRE.get())) return;
                l.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                if (ShipFires.tryIgnite(l, p)) { Compartment c = aBord(l, p); if (c != null) noter(l, c, q, "feu mis volontairement"); }
            }));
        } else if (flamme(b) && aBord(l, p) != null) FLAMMES.put(PowerGrid.key(l, p), new int[]{0});
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClic(PlayerInteractEvent.RightClickBlock e) {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel l)) return;
        ItemStack s = e.getItemStack();
        if ((s.is(Items.FLINT_AND_STEEL) || s.is(Items.FIRE_CHARGE)) && (l.getBlockState(e.getPos()).is(BlockTags.CANDLES) || l.getBlockState(e.getPos()).is(BlockTags.CAMPFIRES)) && aBord(l, e.getPos()) != null) {
            String k = PowerGrid.key(l, e.getPos());
            l.getServer().tell(new net.minecraft.server.TickTask(l.getServer().getTickCount(), () -> FLAMMES.putIfAbsent(k, new int[]{0})));
        }
    }

    /** Balle qui touche un bloc : grand risque dans l'ergol, moyen dans un appareil sous tension ou ce qui brûle, infime ailleurs. */
    public static void balle(ServerLevel l, BlockPos p, BlockPos devant, ServerPlayer qui) {
        if (aBord(l, devant) == null) return;
        var be = l.getBlockEntity(p); boolean ergol = be instanceof fr.wecraft.rebirth.giant.Cuves.Ergol || be instanceof fr.wecraft.rebirth.giant.GiantPartBlockEntity g && g.coreBe() instanceof fr.wecraft.rebirth.giant.Cuves.Ergol;
        boolean courant = !ergol && sousTension(l, p), tissu = !ergol && !courant && brule(l, p);
        if (!malchance(l, ergol ? .3 : courant ? .06 : tissu ? .05 : .003)) return;
        if (ergol || courant) courtCircuit(l, p);
        depart(l, devant, ergol ? 4 : 1, qui, ergol ? "balle dans la réserve d'ergol" : courant ? "balle dans un appareil sous tension" : "balle perdue");
    }
    /** Gerbe de thermite : ce qui traîne autour prend feu le plus souvent. */
    public static void thermite(ServerLevel l, BlockPos p) { if (malchance(l, .75)) depart(l, p, 2, null, "thermite"); }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel l)) return;
        BlockPos p = BlockPos.containing(e.getExplosion().center());
        if (aBord(l, p) != null && malchance(l, .7)) l.getServer().tell(new net.minecraft.server.TickTask(l.getServer().getTickCount() + 2, () -> depart(l, p, 3, null, "explosion")));
    }

    /* ============================================================ détection, alerte */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer s = e.getServer(); int t = s.getTickCount();
        if (t % 20 != 9) return;
        surveiller(s);
        reacteur(s);
        if (t % 100 == 9) flammes(s);
    }

    static void surveiller(MinecraftServer s) {
        Set<Compartment> vus = new HashSet<>();
        for (ServerLevel l : s.getAllLevels()) {
            long now = l.getGameTime();
            for (Map.Entry<Compartment, Integer> en : ShipFires.pieces(l).entrySet()) {
                Compartment c = en.getKey(); vus.add(c);
                Feu f = FEUX.computeIfAbsent(c, k -> new Feu()); f.level = l; f.foyers = en.getValue(); f.secondes++; f.calme = 0;
                boolean vu = ShipFires.seen(c, now);
                if (!f.connu && (vu || f.secondes >= RebirthConfig.FEU_DETECTION.get() && bouche(l, c))) { f.connu = true; alerter(s, l, c, vu); }
                if (f.connu) { ShipFires.detected(c, now); if (f.secondes % 12 == 0) sonner(l, c); }
            }
        }
        FEUX.entrySet().removeIf(en -> {
            Compartment c = en.getKey(); Feu f = en.getValue();
            if (vus.contains(c)) return false;
            if (++f.calme < 6) return false;   // une braise peut encore repartir
            COURTS.remove(c);
            if (f.noye) ShipFires.stopSuppress(c);
            if (f.connu && CompartmentManager.get(f.level).all().contains(c)) {
                ShipStores.alerte(s, "Incendie éteint : " + nom(f.level, c) + (f.noye ? ". L'air revient par les bouches, attendez avant d'entrer." : "."), false);
                fr.wecraft.rebirth.damage.ConsoleFaults.done(s, "fire", null, "éteint");
            }
            return true;
        });
    }

    private static void alerter(MinecraftServer s, ServerLevel l, Compartment c, boolean detecteur) {
        ShipStores.alerte(s, "Incendie détecté : " + nom(l, c) + (detecteur ? "." : " (fumée dans l'aération).") + (COURTS.contains(c) ? " Origine électrique probable." : "") + " Évacuez la pièce, puis lancez l'extinction à l'azote depuis la console ou l'écran « État du vaisseau ».", true);
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (fr.wecraft.rebirth.comms.Comms.qualite(p) > 0.3) { p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 1f, 1.1f); p.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.MASTER, .8f, .7f); }
        sonner(l, c);
    }
    /** Sirène de la pièce, par ses bouches. */
    private static void sonner(ServerLevel l, Compartment c) {
        int n = 0;
        for (long v : c.vents()) { BlockPos p = BlockPos.of(v); if (l.isLoaded(p)) { l.playSound(null, p, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.8f, 1.5f); l.playSound(null, p, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1.8f, 1.1f); if (++n >= 3) return; } }
    }

    /* ============================================================ extinction */

    /** Incendies connus de l'équipage : { id, room, sec, on (azote lancé), can }. */
    public static JsonArray json(MinecraftServer s) {
        JsonArray a = new JsonArray();
        for (Map.Entry<Compartment, Feu> en : FEUX.entrySet()) {
            Feu f = en.getValue(); if (!f.connu || f.calme > 0) continue;
            JsonObject o = new JsonObject(); o.addProperty("id", cle(f.level, en.getKey())); o.addProperty("zone", fr.wecraft.rebirth.meridian.ShipSnapshot.roomId(f.level, en.getKey())); o.addProperty("room", nom(f.level, en.getKey())); o.addProperty("sec", f.secondes);
            o.addProperty("on", ShipFires.suppressing(en.getKey(), f.level.getGameTime())); o.addProperty("can", equipee(f.level, en.getKey())); a.add(o);
        }
        return a;
    }
    /** L'azote peut-il arriver dans cette pièce : une bouche d'aération ou un diffuseur. */
    public static boolean equipee(ServerLevel l, Compartment c) { return bouche(l, c) || ShipFires.hasSuppressor(c, l.getGameTime()); }

    /** Lance l'extinction de la pièce {@code id} (vide : le premier incendie connu). Renvoie une raison de refus, ou null. */
    @Nullable public static String lancer(MinecraftServer s, String id, String qui) {
        for (Map.Entry<Compartment, Feu> en : FEUX.entrySet()) {
            Feu f = en.getValue();
            if (f.connu && (id.isEmpty() || id.equals(cle(f.level, en.getKey())))) return lancer(s, f.level, en.getKey(), qui);
        }
        return "Aucun incendie détecté.";
    }
    @Nullable public static String lancer(MinecraftServer s, ServerLevel l, Compartment c, String qui) {
        long now = l.getGameTime();
        if (!equipee(l, c)) return "Ni bouche d'aération ni diffuseur dans cette pièce : il faut un extincteur.";
        if (ShipStores.get(s).partN2() <= 0.001) return "Réserve d'azote vide : il faut un extincteur.";
        if (ShipFires.suppressing(c, now)) return "Extinction déjà en cours dans cette pièce.";
        ShipFires.suppress(c, now + NOYER);
        Feu f = FEUX.get(c); if (f != null) f.noye = true;
        ShipStores.alerte(s, "Extinction à l'azote lancée : " + nom(l, c) + (qui == null || qui.isEmpty() ? "" : ", par " + qui) + ". Sortez : il n'y aura plus d'air dans la pièce.", true);
        for (long v : c.vents()) if (l.isLoaded(BlockPos.of(v))) l.playSound(null, BlockPos.of(v), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.6f, .5f);
        return null;
    }

    /** Appelé chaque seconde par la ventilation : pendant l'extinction, l'azote de la réserve prend la place de l'oxygène. */
    public static boolean noyer(MinecraftServer s, ServerLevel l, Compartment c, double vol) {
        if (!ShipFires.suppressing(c, l.getGameTime())) return false;
        ShipStores st = ShipStores.get(s); var gas = c.gas();
        double part = gas.get(Substance.O2) * 0.14, pris = st.take(Substance.N2, part);
        if (pris <= 0) return false;
        if (c.o2KPa() > 5) { gas.add(Substance.O2, -pris); gas.add(Substance.N2, pris); }
        int n = 0; RandomSource r = l.getRandom();
        for (long v : c.vents()) {
            BlockPos p = BlockPos.of(v); if (!l.isLoaded(p) || ++n > 6) continue;
            l.sendParticles(ParticleTypes.CLOUD, p.getX() + .5, p.getY() - .4, p.getZ() + .5, 14, .35, .2, .35, .05);
            if (r.nextInt(2) == 0) l.playSound(null, p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f, .4f);
        }
        return true;
    }

    /** Éteint tout, tout de suite (orga). */
    public static int toutEteindre(MinecraftServer s) {
        int n = 0; for (ServerLevel l : s.getAllLevels()) for (Compartment c : new ArrayList<>(ShipFires.pieces(l).keySet())) n += ShipFires.extinguishRoom(l, c);
        return n;
    }
    /** Flamme déjà posée, retrouvée en chargeant le monde. */
    public static void flammeVue(ServerLevel l, BlockPos p) { FLAMMES.putIfAbsent(PowerGrid.key(l, p), new int[]{0}); }
    public static boolean estFlamme(BlockState b) { return flamme(b); }
    @SubscribeEvent public static void onArret(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { FEUX.clear(); COURTS.clear(); FLAMMES.clear(); dernier = -1; }

    /** Auto-test : un feu dans cette pièce ventilée, de l'étincelle à l'alerte puis à l'extinction par l'azote. */
    @Nullable public static String essai(ServerLevel l, Compartment c, BlockPos at) {
        MinecraftServer s = l.getServer(); ShipStores st = ShipStores.get(s); double n2 = st.n2;
        try {
            FEUX.clear(); COURTS.clear(); st.n2 = ShipStores.capN2(); c.setPartialPressures(21.2, 79.0, 0.04);
            if (!electrique(l, c, 3, "auto-test")) return "aucun foyer (pièce " + c.status() + ")"; if (!couve(c)) return "court-circuit non signalé par la lumière";
            if (!bouche(l, c)) return "pièce sans bouche";
            for (int i = 1; i < RebirthConfig.FEU_DETECTION.get(); i++) surveiller(s);
            Feu f = FEUX.get(c); if (f == null) return "feu non suivi"; if (f.connu) return "détecté trop tôt";
            surveiller(s); if (!f.connu || json(s).isEmpty()) return "fumée non détectée"; if (couve(c) || !connu(c)) return "alerte sans changer la lumière";
            String e = lancer(s, cle(l, c), "auto-test"); if (e != null) return e;
            double a = st.n2, p = c.pressureKPa(); for (int i = 0; i < 25; i++) noyer(s, l, c, c.volume());
            if (ShipFires.canBurn(l, c)) return String.format(java.util.Locale.ROOT, "l'azote n'étouffe pas le feu : %.1f kPa d'oxygène", c.o2KPa());
            if (st.n2 >= a) return "azote non consommé"; if (Math.abs(c.pressureKPa() - p) > 2) return "pression " + p + " puis " + c.pressureKPa();
            for (BlockPos q : ShipFires.fires(l, c)) ShipFires.burn(l, q, l.getRandom());
            if (!ShipFires.fires(l, c).isEmpty()) return "foyers encore allumés";
            for (int i = 0; i < 7; i++) surveiller(s);
            if (FEUX.containsKey(c) || ShipFires.suppressing(c, l.getGameTime())) return "incendie non clos";
            return null;
        } finally { ShipFires.extinguishRoom(l, c); ShipFires.stopSuppress(c); FEUX.clear(); COURTS.clear(); st.n2 = n2; c.setPartialPressures(21.2, 79.0, 0.04); }
    }
}

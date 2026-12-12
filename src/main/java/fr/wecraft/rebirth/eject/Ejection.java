package fr.wecraft.rebirth.eject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chip.ShipLightBlock;
import fr.wecraft.rebirth.chip.ShipLights;
import fr.wecraft.rebirth.compat.sable.SableEject;
import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.registry.ModSounds;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/**
 * Pièces éjectables. Une pièce est déclarée par {@code /ejectable <pos1> <pos2> [nom]} (murs compris) et doit avoir au
 * moins un mur en contact avec le vide. La console Meridian l'éjecte après deux codes d'officier ; la séquence :
 * alarme et lumières clignotantes (pièce et alentours), repères au sol vers les sorties, fermeture puis scellage lent
 * des portes, détachement (entité physique Sable / Create Aeronautics) dans un jet de fumée, dérive lente, et
 * suppression avec explosions au bout de 25 minutes.
 */
public final class Ejection {
    private Ejection() {}

    /* Chronologie de la séquence, en ticks. */
    static final int T_DOORS = 300, T_DOOR_STEP = 30, T_SEAL = 560, T_DETACH = 640, T_SMOKE_END = 720;
    /** Abandon possible jusqu'au détachement. */
    public static final long DRIFT_MS = 25L * 60 * 1000;
    private static final int MAX_VOLUME = 4_000_000, AROUND = 12, VOID_RAY = 24;

    public static final class Zone {
        public final String id;
        public String name;
        public final String dim;
        public final BlockPos min, max;
        public Direction out;                  // côté du vide (sens de l'éjection)
        public String state = "attached";      // attached | ejecting | ejected | gone
        public UUID sub;                       // entité Sable
        public long removeAt;                  // heure murale de la suppression (ms)
        public Vec3 last;                      // dernière position connue de l'entité
        /** Section d'anneau (DeckLayout) : identifiant de l'anneau et numéro de section (0…), sinon null. */
        public String ring; public int index;
        /** Tronçon maintenu chargé autour de la pièce en dérive (sinon Sable la décharge et elle disparaît de la simulation). */
        public long forced = Long.MIN_VALUE;
        /** Portes scellées par la séquence (pour /undo eject). */
        public final List<String> sealed = new ArrayList<>();
        transient fr.wecraft.rebirth.meridian.DeckLayout.Ring geo;
        Zone(String id, String name, String dim, BlockPos min, BlockPos max, Direction out) {
            this.id = id; this.name = name; this.dim = dim; this.min = min; this.max = max; this.out = out;
        }
        public AABB box() { return new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1); }
        public Vec3 center() { return box().getCenter(); }
        public boolean contains(double x, double y, double z) {
            if (!(x >= min.getX() && x < max.getX() + 1 && y >= min.getY() && y < max.getY() + 1 && z >= min.getZ() && z < max.getZ() + 1)) return false;
            return ring == null || geo == null || inSection(geo, index, x, y, z);
        }
        /** Identifiant de section Meridian : celui de la section d'anneau, ou « ej-<id> ». */
        public String sectionId() { return ring != null ? ring + "-" + (index + 1) : "ej-" + id; }
    }

    /* ------------------------------------------------------------ stockage */

    public static final class Store extends SavedData {
        final Map<String, Zone> zones = new LinkedHashMap<>();
        int seq = 1, revision;

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider reg) {
            ListTag l = new ListTag();
            for (Zone z : zones.values()) {
                CompoundTag t = new CompoundTag();
                t.putString("id", z.id); t.putString("name", z.name); t.putString("dim", z.dim);
                t.put("min", NbtUtils.writeBlockPos(z.min)); t.put("max", NbtUtils.writeBlockPos(z.max));
                t.putString("out", z.out.getName()); t.putString("state", z.state);
                if (z.sub != null) t.putUUID("sub", z.sub);
                t.putLong("removeAt", z.removeAt);
                if (z.last != null) { t.putDouble("lx", z.last.x); t.putDouble("ly", z.last.y); t.putDouble("lz", z.last.z); }
                if (z.ring != null) { t.putString("ring", z.ring); t.putInt("index", z.index); }
                t.putLong("forced", z.forced);
                ListTag sd = new ListTag();
                for (String d : z.sealed) sd.add(net.minecraft.nbt.StringTag.valueOf(d));
                t.put("sealed", sd);
                l.add(t);
            }
            tag.put("zones", l);
            tag.putInt("seq", seq);
            return tag;
        }

        static Store load(CompoundTag tag, HolderLookup.Provider reg) {
            Store s = new Store();
            s.seq = Math.max(1, tag.getInt("seq"));
            for (var e : tag.getList("zones", 10)) {
                CompoundTag t = (CompoundTag) e;
                BlockPos a = NbtUtils.readBlockPos(t, "min").orElse(BlockPos.ZERO), b = NbtUtils.readBlockPos(t, "max").orElse(BlockPos.ZERO);
                Direction d = Direction.byName(t.getString("out"));
                Zone z = new Zone(t.getString("id"), t.getString("name"), t.getString("dim"), a, b, d == null ? Direction.UP : d);
                z.state = t.getString("state").isEmpty() ? "attached" : t.getString("state");
                if (t.hasUUID("sub")) z.sub = t.getUUID("sub");
                z.removeAt = t.getLong("removeAt");
                if (t.contains("lx")) z.last = new Vec3(t.getDouble("lx"), t.getDouble("ly"), t.getDouble("lz"));
                if (t.contains("ring")) { z.ring = t.getString("ring"); z.index = t.getInt("index"); }
                for (var sd : t.getList("sealed", 8)) z.sealed.add(sd.getAsString());
                z.forced = t.contains("forced") ? t.getLong("forced") : Long.MIN_VALUE;
                s.zones.put(z.id, z);
            }
            return s;
        }
        void changed() { revision++; setDirty(); }
    }

    private static Store cached; private static MinecraftServer cachedServer;
    public static Store store(MinecraftServer server) {
        if (cached == null || cachedServer != server) {
            cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_ejectables");
            cachedServer = server;
            for (Zone z : cached.zones.values()) if (z.state.equals("ejecting")) z.state = "attached";   // séquence interrompue par un arrêt
            var layout = fr.wecraft.rebirth.meridian.DeckLayout.get(server);
            for (Zone z : cached.zones.values()) if (z.ring != null) z.geo = layout.ring(z.ring);
        }
        return cached;
    }

    public static int revision(MinecraftServer server) {
        Store s = store(server);
        int h = s.revision * 31 + s.zones.size();
        for (Zone z : s.zones.values()) h = h * 31 + z.state.hashCode();
        return h;
    }

    public static java.util.Collection<Zone> zones(MinecraftServer server) { return store(server).zones.values(); }

    @Nullable
    static ServerLevel level(MinecraftServer server, String dim) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim)));
    }

    /* ------------------------------------------------------------ vide */

    /** Côté de la boîte qui donne sur le vide (le plus de cases ouvertes sur l'extérieur), ou null. */
    @Nullable
    static Direction voidSide(ServerLevel level, BlockPos min, BlockPos max) { return voidSide(level, min, max, null); }

    /** Côté le plus ouvert sur le vide, en excluant éventuellement un côté (le bas). */
    @Nullable
    static Direction voidSide(ServerLevel level, BlockPos min, BlockPos max, @Nullable Direction exclude) {
        Direction best = null;
        int bestN = 0;
        for (Direction d : Direction.values()) {
            if (d == exclude) continue;
            int n = voidCount(level, min, max, d);
            if (n > bestN) { bestN = n; best = d; }
        }
        return best;
    }

    /** Nombre de points (échantillonnés) de la face d donnant sur le vide. */
    static int voidCount(ServerLevel level, BlockPos min, BlockPos max, Direction d) {
        CompartmentManager cm = CompartmentManager.get(level);
        {
            int n = 0;
            int x0 = min.getX(), x1 = max.getX(), y0 = min.getY(), y1 = max.getY(), z0 = min.getZ(), z1 = max.getZ();
            switch (d) {
                case WEST -> x1 = x0 = min.getX() - 1; case EAST -> x0 = x1 = max.getX() + 1;
                case DOWN -> y1 = y0 = min.getY() - 1; case UP -> y0 = y1 = max.getY() + 1;
                case NORTH -> z1 = z0 = min.getZ() - 1; default -> z0 = z1 = max.getZ() + 1;
            }
            int step = Math.max(1, (int) Math.sqrt((double) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1) / 400.0));
            for (int x = x0; x <= x1; x += step) for (int y = y0; y <= y1; y += step) for (int z = z0; z <= z1; z += step)
                if (openToVoid(level, cm, new BlockPos(x, y, z), d)) n++;
            return n;
        }
    }

    /** Direction regardée par le joueur, ramenée à un axe ; jamais le bas (on prend alors l'horizontale dominante). */
    @Nullable
    static Direction lookDir(CommandSourceStack src) {
        if (!(src.getEntity() instanceof net.minecraft.world.entity.player.Player pl)) return null;
        Vec3 l = pl.getLookAngle();
        Direction d = Direction.getNearest(l.x, l.y, l.z);
        if (d == Direction.DOWN) d = Direction.getNearest(l.x, 0, l.z);
        return d;
    }

    /** Sens d'éjection : celui demandé s'il donne sur le vide, sinon le côté le plus ouvert (hors bas). */
    @Nullable
    static Direction chooseOut(ServerLevel level, BlockPos min, BlockPos max, @Nullable Direction wanted) {
        if (wanted != null && wanted != Direction.DOWN && voidCount(level, min, max, wanted) > 0) return wanted;
        return voidSide(level, min, max, Direction.DOWN);
    }

    private static String diag(ServerLevel level, Zone z) {
        CompartmentManager cm = CompartmentManager.get(level);
        BlockPos p = BlockPos.containing(z.center()).relative(z.out, 1 + switch (z.out.getAxis()) {
            case X -> (z.max.getX() - z.min.getX()) / 2; case Y -> (z.max.getY() - z.min.getY()) / 2; default -> (z.max.getZ() - z.min.getZ()) / 2; });
        StringBuilder sb = new StringBuilder();
        BlockPos.MutableBlockPos q = p.mutable();
        for (int i = 0; i < 6; i++, q.move(z.out)) {
            var c = cm.at(q);
            sb.append(q.toShortString()).append('=').append(level.getBlockState(q).getBlock().getName().getString())
              .append(c == null ? "" : "/" + c.status()).append(level.isLoaded(q) ? "" : "/unloaded").append(' ');
        }
        return sb.toString();
    }

    private static boolean openToVoid(ServerLevel level, CompartmentManager cm, BlockPos p, Direction d) {
        BlockPos.MutableBlockPos q = p.mutable();
        for (int i = 0; i < VOID_RAY; i++) {
            if (!level.isLoaded(q) || level.isOutsideBuildHeight(q)) return i > 0;
            BlockState s = level.getBlockState(q);
            if (!s.getCollisionShape(level, q).isEmpty() || !s.getFluidState().isEmpty()) return false;
            var comp = cm.at(q);
            if (comp != null && comp.status() == fr.wecraft.rebirth.atmosphere.Compartment.Status.SEALED) return false;   // une pièce étanche, pas le vide
            q.move(d);
        }
        return true;
    }

    /* ------------------------------------------------------------ commandes */

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("undo").requires(s -> s.hasPermission(2))
                .then(Commands.literal("eject").then(Commands.argument("id", StringArgumentType.word())
                        .suggests((c, b) -> { for (Zone z : store(c.getSource().getServer()).zones.values()) if (!z.state.equals("attached")) b.suggest(z.id); return b.buildFuture(); })
                        .executes(c -> {
                            String err = undo(c.getSource().getServer(), StringArgumentType.getString(c, "id"));
                            return err == null || err.startsWith("ok:") ? say(c, err == null ? "Éjection annulée." : err.substring(3), false) : say(c, err, true);
                        }))));
        e.getDispatcher().register(Commands.literal("ejectable").requires(s -> s.hasPermission(2))
                .then(Commands.literal("liste").executes(Ejection::cmdList))
                .then(Commands.literal("retirer").then(Commands.argument("id", StringArgumentType.word()).executes(Ejection::cmdRemove)))
                .then(Commands.literal("tester").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    String err = start(c.getSource().getServer(), StringArgumentType.getString(c, "id"));
                    return say(c, err == null ? "Séquence d'éjection lancée (test, sans codes)." : err, err != null);
                })))
                .then(Commands.literal("direction").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    String err = redirect(c.getSource(), StringArgumentType.getString(c, "id"));
                    return err.startsWith("ok:") ? say(c, err.substring(3), false) : say(c, err, true);
                })))
                .then(Commands.literal("annuler").then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                    String err = abort(c.getSource().getServer(), StringArgumentType.getString(c, "id"));
                    return say(c, err == null ? "Séquence annulée." : err, err != null);
                })))
                .then(Commands.literal("section").then(Commands.argument("section", StringArgumentType.word())
                        .suggests((c, b) -> { for (var r : fr.wecraft.rebirth.meridian.DeckLayout.get(c.getSource().getServer()).rings()) for (int k = 1; k <= r.sections(); k++) b.suggest(r.id() + "-" + k); return b.buildFuture(); })
                        .executes(c -> cmdSection(c, null))
                        .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> cmdSection(c, StringArgumentType.getString(c, "nom"))))))
                .then(Commands.argument("pos1", BlockPosArgument.blockPos()).then(Commands.argument("pos2", BlockPosArgument.blockPos())
                        .executes(c -> cmdAdd(c, null))
                        .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> cmdAdd(c, StringArgumentType.getString(c, "nom")))))));
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg, boolean err) {
        if (err) c.getSource().sendFailure(Component.literal(msg));
        else c.getSource().sendSuccess(() -> Component.literal(msg), true);
        return err ? 0 : 1;
    }

    private static int cmdAdd(CommandContext<CommandSourceStack> c, @Nullable String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        BlockPos a = BlockPosArgument.getLoadedBlockPos(c, "pos1"), b = BlockPosArgument.getLoadedBlockPos(c, "pos2");
        ServerLevel level = c.getSource().getLevel();
        String err = add(level, a, b, name, lookDir(c.getSource()));
        if (err != null && !err.startsWith("ok:")) return say(c, err, true);
        return say(c, err.substring(3), false);
    }

    private static int cmdSection(CommandContext<CommandSourceStack> c, @Nullable String name) {
        String r = addSection(c.getSource().getServer(), StringArgumentType.getString(c, "section"), name, lookDir(c.getSource()));
        return r.startsWith("ok:") ? say(c, r.substring(3), false) : say(c, r, true);
    }

    /** Une section d'anneau (DeckLayout) : 0 = haut, sens horaire vu de face, comme DeckLayout.locate. */
    static boolean inSection(fr.wecraft.rebirth.meridian.DeckLayout.Ring r, int k, double x, double y, double z) {
        double along = r.axis() == 'x' ? x : z;
        if (along < r.a0() || along > r.a1() + 1) return false;
        double dv = y - r.c1(), dh = (r.axis() == 'x' ? z : x) - r.c2();
        double rad = Math.sqrt(dv * dv + dh * dh);
        if (rad < r.r0() - 1.5 || rad > r.r1() + 1.5) return false;           // murs intérieur et extérieur compris
        double ang = Math.atan2(dh, dv);
        if (ang < 0) ang += 2 * Math.PI;
        return Math.min(r.sections() - 1, (int) Math.floor(ang / (2 * Math.PI) * r.sections())) == k;
    }

    /** Déclare une section d'anneau éjectable, avec toutes ses pièces. Renvoie « ok:message » ou une erreur. */
    public static String addSection(MinecraftServer server, String sectionId, @Nullable String name) { return addSection(server, sectionId, name, null); }

    public static String addSection(MinecraftServer server, String sectionId, @Nullable String name, @Nullable Direction wanted) {
        int dash = sectionId.lastIndexOf('-');
        var layout = fr.wecraft.rebirth.meridian.DeckLayout.get(server);
        var r = dash > 0 ? layout.ring(sectionId.substring(0, dash)) : null;
        int k;
        try { k = Integer.parseInt(sectionId.substring(dash + 1)) - 1; } catch (RuntimeException e) { k = -1; }
        if (r == null || k < 0 || k >= r.sections()) return "Section d'anneau inconnue : " + sectionId + " (forme anneau-numéro, par exemple R1-3).";
        ServerLevel level = level(server, r.dim());
        if (level == null) return "Dimension de l'anneau introuvable.";
        Store st = store(server);
        for (Zone z : st.zones.values()) if (sectionId.equals(z.ring + "-" + (z.index + 1)) && !z.state.equals("gone")) return "Cette section est déjà éjectable (" + z.id + ").";
        // Boîte englobante du secteur
        int ax0 = r.a0(), ax1 = r.a1();
        double a0 = 2 * Math.PI * k / r.sections(), a1 = 2 * Math.PI * (k + 1) / r.sections();
        double minV = Double.MAX_VALUE, maxV = -Double.MAX_VALUE, minH = Double.MAX_VALUE, maxH = -Double.MAX_VALUE;
        for (int i = 0; i <= 32; i++) {
            double a = a0 + (a1 - a0) * i / 32;
            for (double rad : new double[] {r.r0() - 1.5, r.r1() + 1.5}) {
                double v = r.c1() + rad * Math.cos(a), h = r.c2() + rad * Math.sin(a);
                minV = Math.min(minV, v); maxV = Math.max(maxV, v); minH = Math.min(minH, h); maxH = Math.max(maxH, h);
            }
        }
        int y0 = (int) Math.floor(minV), y1 = (int) Math.floor(maxV), h0 = (int) Math.floor(minH), h1 = (int) Math.floor(maxH);
        BlockPos min = r.axis() == 'x' ? new BlockPos(ax0, y0, h0) : new BlockPos(h0, y0, ax0);
        BlockPos max = r.axis() == 'x' ? new BlockPos(ax1, y1, h1) : new BlockPos(h1, y1, ax1);
        // Le vide, côté extérieur de l'anneau, au milieu du secteur
        double mid = (a0 + a1) / 2;
        double dv = Math.cos(mid), dh = Math.sin(mid);
        Direction out = Math.abs(dv) >= Math.abs(dh) ? (dv > 0 ? Direction.UP : Direction.DOWN)
                : r.axis() == 'x' ? (dh > 0 ? Direction.SOUTH : Direction.NORTH) : (dh > 0 ? Direction.EAST : Direction.WEST);
        CompartmentManager cm = CompartmentManager.get(level);
        int open = 0;
        for (int i = 1; i < 8; i++) for (int s = 0; s < 4; s++) {
            double a = a0 + (a1 - a0) * i / 8;
            double along = ax0 + (ax1 - ax0) * (s + 0.5) / 4;
            double v = r.c1() + (r.r1() + 2) * Math.cos(a), h = r.c2() + (r.r1() + 2) * Math.sin(a);
            BlockPos p = r.axis() == 'x' ? BlockPos.containing(along, v, h) : BlockPos.containing(h, v, along);
            Direction d = Math.abs(Math.cos(a)) >= Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? Direction.UP : Direction.DOWN)
                    : r.axis() == 'x' ? (Math.sin(a) > 0 ? Direction.SOUTH : Direction.NORTH) : (Math.sin(a) > 0 ? Direction.EAST : Direction.WEST);
            if (openToVoid(level, cm, p, d)) open++;
        }
        if (open == 0) return "Refusé : l'extérieur de cette section ne donne pas sur le vide.";
        if (wanted != null && wanted != Direction.DOWN && voidCount(level, min, max, wanted) > 0) out = wanted;
        else if (out == Direction.DOWN) {
            Direction alt = voidSide(level, min, max, Direction.DOWN);
            if (alt == null) return "Refusé : seul le bas de cette section donne sur le vide (on n'éjecte jamais vers le bas).";
            out = alt;
        }
        String id = "E" + (st.seq++);
        Zone z = new Zone(id, name == null || name.isBlank() ? r.name() + " · section " + (k + 1) : name.trim(), r.dim(), min, max, out);
        z.ring = r.id(); z.index = k; z.geo = r;
        st.zones.put(id, z);
        st.changed();
        return "ok:Section d'anneau « " + z.name + " » éjectable (" + id + ", toutes ses pièces, vide côté " + sideName(out) + ").";
    }

    /** Pièce éjectable correspondant à une section Meridian (« ej-E3 » ou section d'anneau « R1-3 »), ou null. */
    @Nullable
    public static String zoneForSection(MinecraftServer server, String sectionId) {
        if (sectionId == null) return null;
        if (sectionId.startsWith("ej-")) return sectionId.substring(3);
        for (Zone z : store(server).zones.values()) if (z.ring != null && sectionId.equals(z.sectionId())) return z.id;
        return null;
    }

    /** Zone d'éjection d'une section d'anneau (pour DeckLayout), ou null. */
    @Nullable
    public static Zone ringZone(MinecraftServer server, String sectionId) {
        for (Zone z : store(server).zones.values()) if (z.ring != null && sectionId.equals(z.sectionId())) return z;
        return null;
    }

    /** Déclare une pièce éjectable. Renvoie « ok:message » ou une erreur. */
    public static String add(ServerLevel level, BlockPos a, BlockPos b, @Nullable String name) { return add(level, a, b, name, null); }

    /** Déclare une pièce éjectable, éjectée vers « wanted » si ce côté donne sur le vide. */
    public static String add(ServerLevel level, BlockPos a, BlockPos b, @Nullable String name, @Nullable Direction wanted) {
        BlockPos min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        BlockPos max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        long vol = (long) (max.getX() - min.getX() + 1) * (max.getY() - min.getY() + 1) * (max.getZ() - min.getZ() + 1);
        if (vol > MAX_VOLUME) return "Pièce trop grande (" + vol + " blocs, maximum " + MAX_VOLUME + ").";
        if (vol < 8) return "Pièce trop petite.";
        Store st = store(level.getServer());
        String dim = level.dimension().location().toString();
        for (Zone z : st.zones.values())
            if (z.dim.equals(dim) && !z.state.equals("gone") && z.box().intersects(new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1)))
                return "Cette zone chevauche la pièce éjectable « " + z.name + " » (" + z.id + ").";
        Direction out = chooseOut(level, min, max, wanted);
        if (out == null) return voidSide(level, min, max) == Direction.DOWN
                ? "Refusé : seul le sol de cette pièce donne sur le vide (on n'éjecte pas vers le bas)."
                : "Refusé : aucun mur de cette pièce ne donne sur le vide. Incluez le mur extérieur dans la sélection.";
        String why = wanted == null ? "" : out == wanted ? " (direction regardée)" : " (mur devant vous côté " + sideName(wanted) + ", éjection vers le côté libre)";
        String id = "E" + (st.seq++);
        Zone z = new Zone(id, name == null || name.isBlank() ? "Pièce éjectable " + id : name.trim(), dim, min, max, out);
        st.zones.put(id, z);
        st.changed();
        return "ok:Pièce éjectable « " + z.name + " » enregistrée (" + id + ", " + vol + " blocs, éjection vers " + sideName(out) + why + ").";
    }

    /** Réoriente une pièce éjectable vers la direction regardée (sinon un côté libre, jamais le bas). */
    static String redirect(CommandSourceStack src, String id) {
        Zone z = store(src.getServer()).zones.get(id);
        if (z == null) { String k = zoneForSection(src.getServer(), id); z = k == null ? null : store(src.getServer()).zones.get(k); }
        if (z == null) return "Pièce éjectable inconnue : " + id;
        if (!z.state.equals("attached")) return "Impossible : « " + z.name + " » n'est pas arrimée.";
        ServerLevel lvl = level(src.getServer(), z.dim);
        if (lvl == null) return "Dimension introuvable.";
        Direction wanted = lookDir(src);
        Direction out = chooseOut(lvl, z.min, z.max, wanted);
        if (out == null) return "Aucun côté de « " + z.name + " » (hors bas) ne donne sur le vide.";
        z.out = out;
        store(src.getServer()).changed();
        return "ok:« " + z.name + " » sera éjectée vers " + sideName(out) + (wanted != null && wanted != out ? " (mur devant vous côté " + sideName(wanted) + ")" : "") + ".";
    }

    static String sideName(Direction d) {
        return switch (d) { case UP -> "haut"; case DOWN -> "bas"; case NORTH -> "nord"; case SOUTH -> "sud"; case EAST -> "est"; default -> "ouest"; };
    }

    private static int cmdList(CommandContext<CommandSourceStack> c) {
        Store st = store(c.getSource().getServer());
        if (st.zones.isEmpty()) return say(c, "Aucune pièce éjectable.", false);
        StringBuilder sb = new StringBuilder("Pièces éjectables :");
        for (Zone z : st.zones.values())
            sb.append("\n ").append(z.id).append(" · ").append(z.name).append(" · ").append(z.min.toShortString()).append(" → ").append(z.max.toShortString())
                    .append(" · vers ").append(sideName(z.out)).append(" · ").append(stateName(z));
        String msg = sb.toString();
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }

    static String stateName(Zone z) {
        return switch (z.state) {
            case "ejecting" -> "séquence en cours";
            case "ejected" -> String.format(Locale.ROOT, "en dérive (suppression dans %d min)", Math.max(0, (z.removeAt - System.currentTimeMillis()) / 60000));
            case "gone" -> "détruite";
            default -> "arrimée";
        };
    }

    private static int cmdRemove(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "id");
        Store st = store(c.getSource().getServer());
        Zone z = st.zones.get(id);
        if (z == null) return say(c, "Pièce éjectable inconnue : " + id, true);
        if (z.state.equals("ejecting") || z.state.equals("ejected")) return say(c, "Impossible : cette pièce est en cours d'éjection.", true);
        st.zones.remove(id);
        st.changed();
        return say(c, "Pièce éjectable « " + z.name + " » retirée.", false);
    }

    /* ------------------------------------------------------------ séquence */

    static final class Run {
        final Zone zone;
        final ServerLevel level;
        int t;
        final List<PressureDoorBlockEntity> doors = new ArrayList<>();
        final Long2IntOpenHashMap floor = new Long2IntOpenHashMap();   // case au sol → distance à la sortie
        int maxDist;
        Run(Zone z, ServerLevel l) { zone = z; level = l; }
    }

    private static final Map<String, Run> RUNS = new HashMap<>();

    /** Lance la séquence d'éjection. Renvoie une erreur, ou null. */
    public static String start(MinecraftServer server, String id) {
        Store st = store(server);
        Zone z = st.zones.get(id);
        if (z == null) return "Pièce éjectable inconnue : " + id;
        if (!z.state.equals("attached")) return "« " + z.name + " » n'est pas arrimée (" + stateName(z) + ").";
        ServerLevel level = level(server, z.dim);
        if (level == null) return "Dimension introuvable : " + z.dim;
        // Jamais vers le bas : la direction enregistrée (celle que regardait l'organisateur) si elle donne toujours sur
        // le vide, sinon un autre côté ouvert sur l'espace.
        Direction out = z.out != Direction.DOWN && (z.ring != null || voidCount(level, z.min, z.max, z.out) > 0) ? z.out : voidSide(level, z.min, z.max, Direction.DOWN);
        if (out == null && z.out == Direction.DOWN)
            return "Éjection refusée : « " + z.name + " » était orientée vers le bas et aucun autre côté ne donne sur le vide (on n'éjecte jamais vers le bas). Réorientez avec /ejectable direction " + z.id + ".";
        if (out != null) z.out = out;
        else RebirthMod.LOGGER.warn("Éjection : « {} » ne semble plus toucher le vide ({}), éjection côté {} conservée.", z.name, diag(level, z), z.out);
        Run r = new Run(z, level);
        for (PressureDoorBlockEntity d : Doors.controllersIn(level, z.box().inflate(1.5))) {
            Vec3 dc = d.box().getCenter();
            boolean near = z.contains(dc.x, dc.y, dc.z);
            for (Direction dd : Direction.values()) near |= z.contains(dc.x + dd.getStepX() * 1.5, dc.y + dd.getStepY() * 1.5, dc.z + dd.getStepZ() * 1.5);
            if (near) r.doors.add(d);
        }
        exits(r);
        RUNS.put(id, r);
        z.state = "ejecting";
        st.changed();
        broadcast(server, "ALERTE : éjection de « " + z.name + " » engagée. Évacuez immédiatement la zone.");
        RebirthMod.LOGGER.info("Éjection : séquence lancée pour {} ({})", z.name, z.id);
        return null;
    }

    /** Annule la séquence tant que la pièce n'est pas détachée. */
    public static String abort(MinecraftServer server, String id) {
        Run r = RUNS.get(id);
        Zone z = store(server).zones.get(id);
        if (z == null) return "Pièce éjectable inconnue : " + id;
        if (r == null) return z.state.equals("attached") ? "Aucune séquence en cours." : "Trop tard : la pièce est déjà détachée.";
        if (r.t >= T_DETACH) return "Trop tard : la pièce est déjà détachée.";
        RUNS.remove(id);
        for (PressureDoorBlockEntity d : r.doors) if (!d.isRemoved()) d.setLockdown(false);
        z.state = "attached";
        store(server).changed();
        refreshLights(r.level, z);
        broadcast(server, "Éjection de « " + z.name + " » annulée.");
        return null;
    }

    /* ------------------------------------------------------------ /undo eject */

    private static java.nio.file.Path snapFile(MinecraftServer server, String id) {
        return server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("rebirth_eject").resolve(id + ".dat");
    }

    /** Copie des blocs (état + données) juste avant le détachement, pour pouvoir tout remettre. */
    private static void snapshot(MinecraftServer server, Zone z, ServerLevel lvl, List<BlockPos> blocks) {
        try {
            CompoundTag root = new CompoundTag();
            ListTag l = new ListTag();
            var reg = lvl.registryAccess();
            for (BlockPos p : blocks) {
                CompoundTag t = new CompoundTag();
                t.putLong("p", p.asLong());
                t.put("s", NbtUtils.writeBlockState(lvl.getBlockState(p)));
                var be = lvl.getBlockEntity(p);
                if (be != null) t.put("e", be.saveWithFullMetadata(reg));
                l.add(t);
            }
            root.put("blocks", l);
            java.nio.file.Path f = snapFile(server, z.id);
            java.nio.file.Files.createDirectories(f.getParent());
            net.minecraft.nbt.NbtIo.writeCompressed(root, f);
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Éjection : copie de « {} » impossible, /undo eject ne pourra pas la remettre", z.name, ex);
        }
    }

    /**
     * Remet une pièce éjectée (ou en cours d'éjection) comme avant : supprime l'entité en dérive, replace les blocs,
     * descelle les portes, et la pièce redevient arrimée. Pour les tests.
     */
    public static String undo(MinecraftServer server, String idOrSection) {
        Store st = store(server);
        Zone z = st.zones.get(idOrSection);
        if (z == null) { String k = zoneForSection(server, idOrSection); z = k == null ? null : st.zones.get(k); }
        if (z == null) return "Pièce éjectable inconnue : " + idOrSection;
        if (z.state.equals("attached")) return "« " + z.name + " » n'a pas été éjectée.";
        ServerLevel lvl = level(server, z.dim);
        if (lvl == null) return "Dimension introuvable : " + z.dim;
        Run run = RUNS.remove(z.id);
        boolean detached = run == null || run.t >= T_DETACH;
        if (z.sub != null) {
            Vec3 at = SableEject.position(lvl, z.sub);
            if (at == null) at = z.last;
            SableEject.remove(lvl, z.sub);
            if (at != null) sweepLater(lvl, around(z, at));
        }
        int placed = 0;
        if (detached) {
            java.nio.file.Path f = snapFile(server, z.id);
            if (!java.nio.file.Files.exists(f)) return "Aucune copie de « " + z.name + " » : impossible de la remettre.";
            try {
                CompoundTag root = net.minecraft.nbt.NbtIo.readCompressed(f, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
                var blocks = lvl.holderLookup(Registries.BLOCK);
                ListTag l = root.getList("blocks", 10);
                List<CompoundTag> withData = new ArrayList<>();
                for (var e : l) {
                    CompoundTag t = (CompoundTag) e;
                    BlockPos p = BlockPos.of(t.getLong("p"));
                    lvl.setBlock(p, NbtUtils.readBlockState(blocks, t.getCompound("s")), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    if (t.contains("e")) withData.add(t);
                    placed++;
                }
                for (CompoundTag t : withData) {
                    BlockPos p = BlockPos.of(t.getLong("p"));
                    var be = lvl.getBlockEntity(p);
                    if (be != null) { be.loadWithComponents(t.getCompound("e"), lvl.registryAccess()); be.setChanged(); }
                }
                for (var e : l) { BlockPos p = BlockPos.of(((CompoundTag) e).getLong("p")); lvl.sendBlockUpdated(p, lvl.getBlockState(p), lvl.getBlockState(p), Block.UPDATE_ALL); lvl.blockUpdated(p, lvl.getBlockState(p).getBlock()); }
            } catch (Exception ex) {
                RebirthMod.LOGGER.error("Éjection : restauration de « {} » impossible", z.name, ex);
                return "Restauration impossible : " + ex.getMessage();
            }
        }
        for (String d : z.sealed) { PressureDoorBlockEntity door = Doors.find(server, d); if (door != null) door.setLockdown(false); }
        if (run != null) for (PressureDoorBlockEntity d : run.doors) if (!d.isRemoved()) d.setLockdown(false);
        z.sealed.clear();
        release(lvl, z);
        z.state = "attached"; z.sub = null; z.removeAt = 0; z.last = null;
        pushes.remove(z.id);
        st.changed();
        refreshLights(lvl, z);
        RebirthMod.LOGGER.info("Éjection : « {} » remise en place ({} blocs)", z.name, placed);
        return "ok:« " + z.name + " » remise en place" + (detached ? " (" + placed + " blocs)" : "") + ", portes descellées.";
    }

    /** Garde chargés les tronçons (3 × 3) autour de la pièce en dérive, et suit son déplacement. */
    /**
     * Rayon (en tronçons) à garder chargé autour de la pièce : toute son emprise plus une marge. Une grosse structure
     * qui déborde sur des tronçons non chargés est figée par le moteur physique (ni mouvement, ni dérive).
     */
    static int loadRadius(Zone z) {
        int half = Math.max(z.max.getX() - z.min.getX(), z.max.getZ() - z.min.getZ()) / 2 + 1;
        return Math.min(12, (half + 15) / 16 + 1);
    }

    static void keepLoaded(ServerLevel lvl, Zone z, Vec3 at) {
        long c = net.minecraft.world.level.ChunkPos.asLong(BlockPos.containing(at));
        if (c == z.forced) return;
        release(lvl, z);
        int cx = net.minecraft.world.level.ChunkPos.getX(c), cz = net.minecraft.world.level.ChunkPos.getZ(c), r = loadRadius(z);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) lvl.setChunkForced(cx + dx, cz + dz, true);
        z.forced = c;
    }

    static void release(ServerLevel lvl, Zone z) {
        if (z.forced == Long.MIN_VALUE) return;
        int cx = net.minecraft.world.level.ChunkPos.getX(z.forced), cz = net.minecraft.world.level.ChunkPos.getZ(z.forced), r = loadRadius(z);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) lvl.setChunkForced(cx + dx, cz + dz, false);
        z.forced = Long.MIN_VALUE;
    }

    /**
     * Particules visibles de loin (jusqu'à 512 blocs) : l'envoi normal ne touche que les joueurs à moins de 32 blocs
     * de chaque particule, si bien qu'autour d'une grande pièce on ne voyait ni fumée ni explosion.
     */
    static <T extends net.minecraft.core.particles.ParticleOptions> void fx(ServerLevel lvl, T type, double x, double y, double zz, int count, double dx, double dy, double dz, double speed) {
        for (net.minecraft.server.level.ServerPlayer p : lvl.players())
            if (p.distanceToSqr(x, y, zz) < 512 * 512) lvl.sendParticles(p, type, true, x, y, zz, count, dx, dy, dz, speed);
    }

    /** Lumière imposée par une séquence en cours (clignotement rouge), ou null. */
    @Nullable
    public static ShipLightBlock.Ambiance flash(ServerLevel level, BlockPos pos) {
        if (RUNS.isEmpty()) return null;
        String dim = level.dimension().location().toString();
        for (Run r : RUNS.values()) {
            if (r.t >= T_DETACH || !r.zone.dim.equals(dim)) continue;
            if (r.zone.box().inflate(AROUND).contains(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5))
                return (r.t / 10) % 2 == 0 ? ShipLightBlock.Ambiance.ALERTE_ROUGE : ShipLightBlock.Ambiance.ETEINT;
        }
        return null;
    }

    public static void onTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        if (!RUNS.isEmpty()) for (Run r : new ArrayList<>(RUNS.values())) step(server, r);
        if (server.getTickCount() % 20 == 0) drift(server);
        if (server.getTickCount() % 2 == 0) propel(server);
        if (!SWEEPS.isEmpty()) sweep(server);
    }

    /* Objets lâchés par une pièce supprimée ou remise en place : détruits aussitôt (pendant 5 s) pour éviter le lag. */
    private record Sweep(ServerLevel level, AABB box, int until) {}
    private static final List<Sweep> SWEEPS = new ArrayList<>();

    static void sweepLater(ServerLevel lvl, AABB box) { SWEEPS.add(new Sweep(lvl, box, lvl.getServer().getTickCount() + 100)); }

    private static void sweep(MinecraftServer server) {
        int now = server.getTickCount();
        for (var it = SWEEPS.iterator(); it.hasNext(); ) {
            Sweep s = it.next();
            for (Entity en : s.level.getEntities((Entity) null, s.box, x -> x instanceof net.minecraft.world.entity.item.ItemEntity || x instanceof net.minecraft.world.entity.ExperienceOrb))
                en.discard();
            if (now > s.until) it.remove();
        }
    }

    /** Zone à nettoyer autour d'un point, à la taille de la pièce. */
    static AABB around(Zone z, Vec3 at) {
        return new AABB(at, at).inflate((z.max.getX() - z.min.getX() + 1) / 2.0 + 6, (z.max.getY() - z.min.getY() + 1) / 2.0 + 6, (z.max.getZ() - z.min.getZ() + 1) / 2.0 + 6);
    }

    /* Propulsion : départ franc (12 blocs/s) sur 10 blocs, décélération sur 40 blocs, puis croisière lente. */
    static final double LAUNCH = 12, LAUNCH_FULL = 10, LAUNCH_END = 50;

    private static void propel(MinecraftServer server) {
        for (Zone z : store(server).zones.values()) {
            if (!z.state.equals("ejected") || z.sub == null) continue;
            ServerLevel lvl = level(server, z.dim);
            if (lvl == null) continue;
            Vec3 p = SableEject.position(lvl, z.sub);
            if (p == null) continue;
            Vec3 n = Vec3.atLowerCornerOf(z.out.getNormal());
            Vec3 v = SableEject.velocity(lvl, z.sub);
            double along = v == null ? 0 : v.dot(n);
            double d = p.subtract(z.center()).dot(n);
            if (d < LAUNCH_END) {
                double target = d < LAUNCH_FULL ? LAUNCH : CRUISE + (LAUNCH - CRUISE) * (1 - (d - LAUNCH_FULL) / (LAUNCH_END - LAUNCH_FULL));
                // Les objets et personnes dans la pièce, ou le frottement contre la coque, la freinent : on corrige à chaque fois.
                if (Math.abs(target - along) > 0.05) SableEject.push(lvl, z.sub, n.scale(target - along), Vec3.ZERO);
            } else if (server.getTickCount() % 20 == 0) {
                // Croisière : Sable endort les corps trop lents ; on entretient une vitesse lente et une légère rotation.
                if (along < CRUISE * 0.85) SableEject.push(lvl, z.sub, n.scale(CRUISE - Math.max(0, along)), new Vec3(0.004, 0.006, 0.003));
                else SableEject.damp(lvl, z.sub, CRUISE * 1.5, SPIN, 0.1);
            }
        }
    }

    private static void step(MinecraftServer server, Run r) {
        Zone z = r.zone;
        ServerLevel lvl = r.level;
        AABB around = z.box().inflate(AROUND);
        Vec3 c = z.center();
        int t = r.t++;
        if (t < T_DETACH) {
            if (t % 50 == 0) {
                lvl.playSound(null, c.x, c.y, c.z, ModSounds.ALARM_5.get(), SoundSource.BLOCKS, 4f, 1f);
                for (PressureDoorBlockEntity d : r.doors) { Vec3 dc = d.box().getCenter(); lvl.playSound(null, dc.x, dc.y, dc.z, ModSounds.ALARM_5.get(), SoundSource.BLOCKS, 2.5f, 1f); }
            }
            if (t % 10 == 0) flashLights(lvl, around);
            if (t % 4 == 0 && t < T_SEAL) markers(r);
            if (t == 0 || t == 200) say(lvl, around, "ÉJECTION DE " + z.name.toUpperCase(Locale.ROOT) + " · ÉVACUEZ PAR LES SORTIES BALISÉES", ChatFormatting.RED);
            if (t == T_DOORS) say(lvl, around, "Fermeture des portes de " + z.name + ".", ChatFormatting.GOLD);
            if (t >= T_DOORS && t < T_SEAL && (t - T_DOORS) % T_DOOR_STEP == 0) {
                int i = (t - T_DOORS) / T_DOOR_STEP;
                if (i < r.doors.size()) {
                    PressureDoorBlockEntity d = r.doors.get(i);
                    if (!d.isRemoved()) d.setOpen(false);
                }
            }
            if (t == T_SEAL) {
                z.sealed.clear();
                for (PressureDoorBlockEntity d : r.doors) if (!d.isRemoved()) {
                    d.setLockdown(true);
                    z.sealed.add(d.doorId());
                    Vec3 dc = d.box().getCenter();
                    lvl.playSound(null, dc.x, dc.y, dc.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.5f, 0.5f);
                    lvl.playSound(null, dc.x, dc.y, dc.z, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.5f, 0.5f);
                }
                say(lvl, around, "Portes scellées. Détachement imminent.", ChatFormatting.DARK_RED);
            }
            if (t > T_SEAL && t % 10 == 0) for (int k = 0; k < 6; k++) {
                Vec3 p = edgePoint(z, lvl.random);
                fx(lvl, ParticleTypes.CLOUD, p.x, p.y, p.z, 2, .1, .1, .1, .02);
            }
            return;
        }
        if (t == T_DETACH) { detach(server, r); return; }
        if (t < T_SMOKE_END) {
            smokeJet(r);
            return;
        }
        RUNS.remove(z.id);
        refreshLights(lvl, z);
    }

    private static void say(ServerLevel lvl, AABB area, String msg, ChatFormatting color) {
        Component m = Component.literal(msg).withStyle(color, ChatFormatting.BOLD);
        for (var p : lvl.players()) if (area.inflate(8).contains(p.position())) p.displayClientMessage(m, true);
    }

    private static void broadcast(MinecraftServer server, String msg) {
        server.getPlayerList().broadcastSystemMessage(Component.literal("[MERIDIAN] " + msg).withStyle(ChatFormatting.RED), false);
    }

    private static void flashLights(ServerLevel lvl, AABB area) {
        for (LongIterator it = ShipLights.positions(lvl).iterator(); it.hasNext(); ) {
            BlockPos p = BlockPos.of(it.nextLong());
            if (!area.contains(p.getX() + .5, p.getY() + .5, p.getZ() + .5) || !lvl.isLoaded(p)) continue;
            BlockState s = lvl.getBlockState(p);
            if (!(s.getBlock() instanceof ShipLightBlock)) continue;
            ShipLightBlock.Ambiance want = ShipLights.current(lvl, p, s.getValue(ShipLightBlock.FACING));
            if (s.getValue(ShipLightBlock.AMBIANCE) != want) lvl.setBlock(p, s.setValue(ShipLightBlock.AMBIANCE, want), Block.UPDATE_CLIENTS);
        }
    }

    private static void refreshLights(ServerLevel lvl, Zone z) {
        flashLights(lvl, z.box().inflate(AROUND));
    }

    /* Repères au sol : distance de chaque case praticable à la porte la plus proche, vagues qui avancent vers la sortie. */
    private static void exits(Run r) {
        Zone z = r.zone;
        ServerLevel lvl = r.level;
        ArrayDeque<Long> q = new ArrayDeque<>();
        for (PressureDoorBlockEntity d : r.doors) {
            AABB b = d.box().inflate(1);
            for (int x = (int) Math.floor(b.minX); x < b.maxX; x++) for (int y = (int) Math.floor(b.minY); y < b.maxY; y++) for (int zz = (int) Math.floor(b.minZ); zz < b.maxZ; zz++) {
                BlockPos p = new BlockPos(x, y, zz);
                if (!z.contains(x + .5, y + .5, zz + .5) || !walkable(lvl, p) || r.floor.containsKey(p.asLong())) continue;
                r.floor.put(p.asLong(), 0);
                q.add(p.asLong());
            }
        }
        while (!q.isEmpty() && r.floor.size() < 6000) {
            long l = q.poll();
            int dist = r.floor.get(l);
            BlockPos p = BlockPos.of(l);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = -1; dy <= 1; dy++) {
                BlockPos n = p.relative(d).above(dy);
                if (r.floor.containsKey(n.asLong()) || !z.contains(n.getX() + .5, n.getY() + .5, n.getZ() + .5) || !walkable(lvl, n)) continue;
                r.floor.put(n.asLong(), dist + 1);
                r.maxDist = Math.max(r.maxDist, dist + 1);
                q.add(n.asLong());
            }
        }
    }

    private static boolean walkable(ServerLevel lvl, BlockPos p) {
        return lvl.getBlockState(p).getCollisionShape(lvl, p).isEmpty() && lvl.getBlockState(p.above()).getCollisionShape(lvl, p.above()).isEmpty()
                && !lvl.getBlockState(p.below()).getCollisionShape(lvl, p.below()).isEmpty();
    }

    private static final DustParticleOptions EXIT = new DustParticleOptions(new Vector3f(0.15f, 1f, 0.35f), 1.2f);

    private static void markers(Run r) {
        int phase = 5 - (r.t / 4) % 6;
        for (var e : r.floor.long2IntEntrySet()) {
            if (e.getIntValue() % 6 != phase) continue;
            BlockPos p = BlockPos.of(e.getLongKey());
            fx(r.level, EXIT, p.getX() + .5, p.getY() + .06, p.getZ() + .5, 1, .18, 0, .18, 0);
        }
        if (r.t % 20 == 0) for (PressureDoorBlockEntity d : r.doors) {
            AABB b = d.box();
            fx(r.level, ParticleTypes.HAPPY_VILLAGER, b.getCenter().x, b.minY + .2, b.getCenter().z, 6, (b.maxX - b.minX) / 3, .1, (b.maxZ - b.minZ) / 3, 0);
        }
    }

    private static Vec3 edgePoint(Zone z, net.minecraft.util.RandomSource rnd) {
        AABB b = z.box();
        Direction o = z.out;
        double x = b.minX + rnd.nextDouble() * (b.maxX - b.minX), y = b.minY + rnd.nextDouble() * (b.maxY - b.minY), zz = b.minZ + rnd.nextDouble() * (b.maxZ - b.minZ);
        switch (o) {
            case WEST -> x = b.minX - .2; case EAST -> x = b.maxX + .2; case DOWN -> y = b.minY - .2; case UP -> y = b.maxY + .2;
            case NORTH -> zz = b.minZ - .2; default -> zz = b.maxZ + .2;
        }
        return new Vec3(x, y, zz);
    }

    /* Jet de fumée : depuis l'ancien emplacement, vers le vide. */
    private static void smokeJet(Run r) {
        Zone z = r.zone;
        Vec3 n = Vec3.atLowerCornerOf(z.out.getNormal());
        AABB b = z.box();
        double area = z.out.getAxis() == Direction.Axis.X ? (b.maxY - b.minY) * (b.maxZ - b.minZ)
                : z.out.getAxis() == Direction.Axis.Y ? (b.maxX - b.minX) * (b.maxZ - b.minZ) : (b.maxX - b.minX) * (b.maxY - b.minY);
        int jets = (int) Math.max(14, Math.min(90, area / 12));   // plus la face est grande, plus il y a de fumée
        for (int k = 0; k < jets; k++) {
            Vec3 p = edgePoint(z, r.level.random);
            fx(r.level, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, p.x, p.y, p.z, 0, n.x, n.y, n.z, 0.35);
            fx(r.level, ParticleTypes.CLOUD, p.x, p.y, p.z, 0, n.x, n.y, n.z, 0.6);
        }
        Vec3 c = z.center();
        if (r.t % 20 == 0) r.level.playSound(null, c.x, c.y, c.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 3f, 0.4f);
    }

    private static void detach(MinecraftServer server, Run r) {
        Zone z = r.zone;
        ServerLevel lvl = r.level;
        Vec3 c = z.center();
        lvl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 4f, 0.5f);
        lvl.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3f, 0.4f);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(z.min, z.max))
            if (!lvl.getBlockState(p).isAir() && z.contains(p.getX() + .5, p.getY() + .5, p.getZ() + .5)) blocks.add(p.immutable());
        snapshot(server, z, lvl, blocks);
        if (SableEject.available()) keepLoaded(lvl, z, c);
        UUID sub = SableEject.available() ? SableEject.assemble(lvl, BlockPos.containing(c), blocks, z.min, z.max, z.name) : null;
        Store st = store(server);
        if (sub != null) {
            z.sub = sub;
            z.state = "ejected";
            z.removeAt = System.currentTimeMillis() + DRIFT_MS;
            z.last = c;
            pushes.put(z.id, 0);
            broadcast(server, "« " + z.name + " » est détachée et dérive hors du vaisseau. Destruction dans 25 minutes.");
        } else {
            // Sans Sable : la pièce part en morceaux dans le vide.
            for (Entity en : lvl.getEntities((Entity) null, z.box(), x -> true)) en.setDeltaMovement(Vec3.atLowerCornerOf(z.out.getNormal()).scale(1.2));
            for (BlockPos p : blocks) {
                if (lvl.getBlockEntity(p) != null) lvl.removeBlockEntity(p);
                lvl.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            for (BlockPos p : blocks) lvl.blockUpdated(p, Blocks.AIR);
            explode(lvl, z.box());
            sweepLater(lvl, z.box().inflate(6));
            z.state = "gone";
            broadcast(server, "« " + z.name + " » a été éjectée.");
        }
        st.changed();
    }

    private static void explode(ServerLevel lvl, AABB b) {
        Vec3 c = b.getCenter();
        fx(lvl, ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 2, (b.maxX - b.minX) / 4, (b.maxY - b.minY) / 4, (b.maxZ - b.minZ) / 4, 0);
        fx(lvl, ParticleTypes.EXPLOSION, c.x, c.y, c.z, 30, (b.maxX - b.minX) / 2, (b.maxY - b.minY) / 2, (b.maxZ - b.minZ) / 2, 0);
        fx(lvl, ParticleTypes.LARGE_SMOKE, c.x, c.y, c.z, 60, (b.maxX - b.minX) / 2, (b.maxY - b.minY) / 2, (b.maxZ - b.minZ) / 2, 0.05);
        fx(lvl, ParticleTypes.LAVA, c.x, c.y, c.z, 25, (b.maxX - b.minX) / 2, (b.maxY - b.minY) / 2, (b.maxZ - b.minZ) / 2, 0);
        lvl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8f, 0.6f);
        lvl.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 8f, 0.4f);
    }

    /* ------------------------------------------------------------ dérive */

    /** Secondes depuis le détachement, par pièce (poussée initiale puis freinage). */
    private static final Map<String, Integer> pushes = new HashMap<>();
    private static final double CRUISE = 0.2, SPIN = 0.01;   // sous ~0,1 bloc/s, Sable endort le corps

    private static void drift(MinecraftServer server) {
        Store st = store(server);
        long now = System.currentTimeMillis();
        for (Zone z : st.zones.values()) {
            if (!z.state.equals("ejected") || z.sub == null) continue;
            ServerLevel lvl = level(server, z.dim);
            if (lvl == null) continue;
            Vec3 p = SableEject.position(lvl, z.sub);
            if (p != null) { z.last = p; st.setDirty(); keepLoaded(lvl, z, p); }
            if (p != null && server.getTickCount() % 60 == 0)
                fx(lvl, ParticleTypes.SMOKE, p.x, p.y, p.z, 4, .8, .8, .8, .01);
            if (now >= z.removeAt) {
                Vec3 at = p != null ? p : z.last;
                if (SableEject.remove(lvl, z.sub) || p == null) {
                    if (at != null) sweepLater(lvl, around(z, at));
                    if (at != null) {
                        AABB b = new AABB(at, at).inflate((z.max.getX() - z.min.getX() + 1) / 2.0, (z.max.getY() - z.min.getY() + 1) / 2.0, (z.max.getZ() - z.min.getZ() + 1) / 2.0);
                        explode(lvl, b);
                        for (int k = 0; k < 4; k++) explode(lvl, b.move(lvl.random.nextGaussian() * 2, lvl.random.nextGaussian() * 2, lvl.random.nextGaussian() * 2).deflate(1));
                    }
                    if (p == null) RebirthMod.LOGGER.warn("Éjection : « {} » n'est pas chargée à l'expiration, elle sera supprimée par Sable à son prochain chargement.", z.name);
                    z.state = "gone";
                    release(lvl, z);
                    pushes.remove(z.id);
                    st.changed();
                    broadcast(server, "« " + z.name + " » a été détruite.");
                }
            }
        }
        // Pièce non chargée à l'expiration : on la supprime dès qu'elle revient.
        for (Zone z : st.zones.values())
            if (z.state.equals("gone") && z.sub != null) {
                ServerLevel lvl = level(server, z.dim);
                if (lvl != null && SableEject.loaded(lvl, z.sub)) SableEject.remove(lvl, z.sub);
            }
    }

    /* ------------------------------------------------------------ Meridian */

    /** Sections Meridian : une par pièce éjectable, avec les pièces (compartiments) qu'elle contient. */
    public static JsonArray sectionsJson(MinecraftServer server, Map<String, List<String>> roomsByZone) {
        JsonArray a = new JsonArray();
        for (Zone z : store(server).zones.values()) {
            if (z.ring != null) continue;     // section d'anneau : envoyée par DeckLayout
            JsonObject s = new JsonObject();
            s.addProperty("id", "ej-" + z.id);
            s.addProperty("name", z.name);
            s.addProperty("ejectable", true);
            s.addProperty("eject", true);
            s.addProperty("state", consoleState(z));
            if (z.state.equals("ejected")) s.addProperty("removeAt", z.removeAt);
            JsonArray rooms = new JsonArray();
            for (String r : roomsByZone.getOrDefault(z.id, List.of())) rooms.add(r);
            s.add("rooms", rooms);
            a.add(s);
        }
        return a;
    }

    public static String consoleState(Zone z) {
        return switch (z.state) { case "ejecting" -> "ejecting"; case "ejected" -> "drifting"; case "gone" -> "ejected"; default -> "attached"; };
    }

    /** Pièce éjectable qui contient ce point, ou null. */
    @Nullable
    public static String zoneAt(MinecraftServer server, String dim, double x, double y, double z) {
        for (Zone zn : store(server).zones.values()) if (zn.ring == null && zn.dim.equals(dim) && zn.contains(x, y, z)) return zn.id;
        return null;
    }

    /** Pour les tests : séquence en cours ? */
    public static boolean running(String id) { return RUNS.containsKey(id); }
    /** Pour les tests : avance la séquence jusqu'au tick donné. */
    public static void fastForward(MinecraftServer server, String id, int tick) {
        Run r = RUNS.get(id);
        while (r != null && r.t < tick && RUNS.containsKey(id)) step(server, r);
    }
}

package fr.wecraft.rebirth.meridian;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.brigadier.context.CommandContext;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.section.Section;
import fr.wecraft.rebirth.section.SectionManager;
import it.unimi.dsi.fastutil.longs.LongIterator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Scan de la forme réelle du vaisseau pour le Meridian : vue de dessus, vue de profil et silhouette de chaque pont.
 * Le balayage est étalé sur plusieurs ticks ; les sections 16³ vides sont sautées, et les sections tournées
 * (anneaux) sont lues dans leur dimension de stockage puis replacées à leur position dans le monde.
 */
public final class HullScanner {
    /** Nombre maximal de cases sur le grand axe (1 case = r blocs de côté). */
    private static final int MAX_CELLS = 384;
    /** Blocs examinés par tick au maximum (une section vide coûte 1). */
    private static final int BUDGET = 200_000;

    private static Job job;

    /* ------------------------------------------------------------ commandes */

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("meridian").then(Commands.literal("coque").requires(s -> s.hasPermission(2))
                .then(Commands.literal("zone").then(Commands.argument("pos1", BlockPosArgument.blockPos()).then(Commands.argument("pos2", BlockPosArgument.blockPos())
                        .executes(HullScanner::cmdZone))))
                .then(Commands.literal("scan").executes(HullScanner::cmdScan))
                .then(Commands.literal("statut").executes(HullScanner::cmdStatus))));
    }

    private static int cmdZone(CommandContext<CommandSourceStack> c) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        BlockPos a = BlockPosArgument.getBlockPos(c, "pos1"), b = BlockPosArgument.getBlockPos(c, "pos2");
        Store st = store(c.getSource().getServer());
        st.dim = c.getSource().getLevel().dimension().location().toString();
        st.min = new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()));
        st.max = new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()));
        st.setDirty();
        int dx = st.max.getX() - st.min.getX() + 1, dy = st.max.getY() - st.min.getY() + 1, dz = st.max.getZ() - st.min.getZ() + 1;
        return say(c, String.format(Locale.ROOT, "Zone du vaisseau enregistrée : %d × %d × %d blocs. Lancez /meridian coque scan.", dx, dy, dz), false);
    }

    private static int cmdStatus(CommandContext<CommandSourceStack> c) {
        if (job != null) return say(c, String.format(Locale.ROOT, "Scan en cours : %d %%.", (int) (job.progress() * 100)), false);
        Store st = store(c.getSource().getServer());
        return say(c, st.min == null ? "Aucune zone définie : le scan utilisera la boîte des compartiments (+64 blocs)."
                : "Zone : " + st.min.toShortString() + " → " + st.max.toShortString() + " (" + st.dim + ")", false);
    }

    private static int cmdScan(CommandContext<CommandSourceStack> c) {
        if (job != null) return say(c, "Un scan est déjà en cours.", true);
        MinecraftServer server = c.getSource().getServer();
        Store st = store(server);
        ServerLevel level;
        BlockPos min, max;
        if (st.min != null) {
            level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(st.dim)));
            min = st.min;
            max = st.max;
        } else {
            level = c.getSource().getLevel();
            BlockPos[] box = compartmentBox(level);
            if (box == null) return say(c, "Aucune zone ni aucun compartiment : définissez la zone avec /meridian coque zone <pos1> <pos2>.", true);
            min = box[0].offset(-64, -32, -64);
            max = box[1].offset(64, 32, 64);
        }
        if (level == null) return say(c, "Dimension de la zone introuvable.", true);
        min = new BlockPos(min.getX(), Math.max(min.getY(), level.getMinBuildHeight()), min.getZ());
        max = new BlockPos(max.getX(), Math.min(max.getY(), level.getMaxBuildHeight() - 1), max.getZ());
        job = new Job(level, min, max, c.getSource());
        return say(c, String.format(Locale.ROOT, "Scan de la coque lancé (%d sections, résolution %d bloc%s par case).",
                job.units.size(), job.r, job.r > 1 ? "s" : ""), false);
    }

    private static BlockPos[] compartmentBox(ServerLevel level) {
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        boolean any = false;
        for (Compartment comp : CompartmentManager.get(level).all()) {
            for (LongIterator it = comp.cells().iterator(); it.hasNext();) {
                long l = it.nextLong();
                int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
                x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z);
                x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z);
                any = true;
            }
        }
        return any ? new BlockPos[] {new BlockPos(x0, y0, z0), new BlockPos(x1, y1, z1)} : null;
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg, boolean error) {
        Component m = Component.literal("[MERIDIAN] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.AQUA);
        if (error) c.getSource().sendFailure(m);
        else c.getSource().sendSuccess(() -> m, true);
        return error ? 0 : 1;
    }

    /* ------------------------------------------------------------ boucle */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (job == null) return;
        try {
            if (job.step()) {
                Job done = job;
                job = null;
                done.finish();
            }
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Scan de coque interrompu", ex);
            job.source.sendFailure(Component.literal("[MERIDIAN] Scan de coque interrompu : " + ex));
            job = null;
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) {
        job = null;
    }

    public static boolean running() {
        return job != null;
    }

    /** Dernier résultat (pour les tests) : nombre de colonnes occupées vues de dessus et nombre de ponts. */
    public static int[] lastResult = null;

    /** Lance un scan sans commande (auto-test). */
    public static void startForTest(ServerLevel level, BlockPos min, BlockPos max) {
        lastResult = null;
        job = new Job(level, min, max, level.getServer().createCommandSourceStack());
    }

    /* ------------------------------------------------------------ le scan */

    private static final class Job {
        final ServerLevel level;
        final CommandSourceStack source;
        final int x0, y0, z0, x1, y1, z1, r, W, H, D, deckH;
        final boolean alongX;
        /** Unités de travail : sections 16³ du monde, puis tranches des sections tournées. */
        final List<long[]> units = new ArrayList<>();
        int next;
        long lastReport;
        final List<Section> sections = new ArrayList<>();
        // Dessus : y du bloc le plus haut et sa couleur, par case (x, z).
        final int[] topY, topCol;
        // Profil (vu depuis le petit côté minimal) : profondeur et couleur, par case (long, y).
        final int[] sideDepth, sideCol;
        final Map<Integer, java.util.BitSet> decks = new TreeMap<>();
        final ServerLevel storage;
        /** Ponts et coursives réglés (/rebirth pont) : [y0, y1] par clé ; null = tranches automatiques. Les anneaux sont exclus. */
        final List<int[]> spans;
        final DeckLayout layout;
        final String dimFull;

        Job(ServerLevel level, BlockPos min, BlockPos max, CommandSourceStack source) {
            this.level = level;
            this.source = source;
            x0 = min.getX(); y0 = min.getY(); z0 = min.getZ();
            x1 = max.getX(); y1 = max.getY(); z1 = max.getZ();
            int span = Math.max(x1 - x0, Math.max(z1 - z0, y1 - y0)) + 1;
            r = Math.max(1, (span + MAX_CELLS - 1) / MAX_CELLS);
            W = (x1 - x0) / r + 1;
            H = (y1 - y0) / r + 1;
            D = (z1 - z0) / r + 1;
            alongX = (x1 - x0) >= (z1 - z0);
            deckH = MeridianConfig.DECK_HEIGHT.get();
            layout = DeckLayout.get(level.getServer());
            dimFull = level.dimension().location().toString();
            if (layout.configured(dimFull)) {
                spans = new ArrayList<>();
                List<DeckLayout.Deck> hd = layout.hullDecks(dimFull);
                for (int i = 0; i < hd.size(); i++) {
                    spans.add(new int[] {hd.get(i).y0(), hd.get(i).y1()});
                    if (i + 1 < hd.size() && hd.get(i).y1() + 1 < hd.get(i + 1).y0()) spans.add(new int[] {hd.get(i).y1() + 1, hd.get(i + 1).y0() - 1});
                }
            } else spans = null;
            topY = new int[W * D];
            topCol = new int[W * D];
            java.util.Arrays.fill(topY, Integer.MIN_VALUE);
            int L = alongX ? W : D;
            sideDepth = new int[L * H];
            sideCol = new int[L * H];
            java.util.Arrays.fill(sideDepth, Integer.MAX_VALUE);
            for (int cx = x0 >> 4; cx <= x1 >> 4; cx++)
                for (int cz = z0 >> 4; cz <= z1 >> 4; cz++)
                    for (int sy = y0 >> 4; sy <= y1 >> 4; sy++) units.add(new long[] {0, cx, sy, cz});
            storage = SectionManager.storageLevel(level.getServer());
            SectionManager sm = SectionManager.get(level.getServer());
            if (sm != null && storage != null) for (Section s : sm.all()) {
                if (!s.dimension.equals(level.dimension())) continue;
                if (s.worldMax.getX() < x0 || s.worldMin.getX() > x1 || s.worldMax.getZ() < z0 || s.worldMin.getZ() > z1) continue;
                int idx = sections.size();
                sections.add(s);
                for (int y = 0; y < s.sy; y += 8) units.add(new long[] {1, idx, y, 0});
            }
        }

        double progress() {
            return units.isEmpty() ? 1 : (double) next / units.size();
        }

        /** Avance le scan ; true quand il est fini. */
        boolean step() {
            int budget = BUDGET;
            while (next < units.size() && budget > 0) {
                long[] u = units.get(next++);
                budget -= u[0] == 0 ? worldSection((int) u[1], (int) u[2], (int) u[3]) : rotatedSlab((int) u[1], (int) u[2]);
            }
            long now = System.currentTimeMillis();
            if (now - lastReport > 5000 && next < units.size()) {
                lastReport = now;
                source.sendSystemMessage(Component.literal(String.format(Locale.ROOT, "[MERIDIAN] Scan de la coque : %d %%", (int) (progress() * 100))).withStyle(ChatFormatting.DARK_AQUA));
            }
            return next >= units.size();
        }

        private int worldSection(int cx, int sy, int cz) {
            LevelChunk chunk = level.getChunk(cx, cz);
            int si = chunk.getSectionIndexFromSectionY(sy);
            if (si < 0 || si >= chunk.getSectionsCount()) return 1;
            LevelChunkSection sec = chunk.getSection(si);
            if (sec.hasOnlyAir()) return 1;
            int bx = cx << 4, by = sy << 4, bz = cz << 4;
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            for (int ly = 0; ly < 16; ly++) {
                int y = by + ly;
                if (y < y0 || y > y1) continue;
                for (int lz = 0; lz < 16; lz++) {
                    int z = bz + lz;
                    if (z < z0 || z > z1) continue;
                    for (int lx = 0; lx < 16; lx++) {
                        int x = bx + lx;
                        if (x < x0 || x > x1) continue;
                        BlockState st = sec.getBlockState(lx, ly, lz);
                        if (st.isAir()) continue;
                        mp.set(x, y, z);
                        record(x, y, z, color(st, level, mp));
                    }
                }
            }
            return 4096;
        }

        /** Tranche de 8 couches d'une section tournée : lue dans le stockage, replacée dans le monde. */
        private int rotatedSlab(int idx, int ys) {
            Section s = sections.get(idx);
            BlockPos.MutableBlockPos sp = new BlockPos.MutableBlockPos();
            int n = 0;
            for (int ly = ys; ly < Math.min(s.sy, ys + 8); ly++)
                for (int lz = 0; lz < s.sz; lz++)
                    for (int lx = 0; lx < s.sx; lx++) {
                        sp.set(s.storageOrigin.getX() + lx, s.storageOrigin.getY() + ly, s.storageOrigin.getZ() + lz);
                        n++;
                        BlockState st = storage.getBlockState(sp);
                        if (st.isAir()) continue;
                        BlockPos w = s.storageToWorld(sp);
                        if (w.getX() < x0 || w.getX() > x1 || w.getY() < y0 || w.getY() > y1 || w.getZ() < z0 || w.getZ() > z1) continue;
                        record(w.getX(), w.getY(), w.getZ(), color(st, storage, sp));
                    }
            return Math.max(1, n);
        }

        private static int color(BlockState st, Level lvl, BlockPos pos) {
            MapColor mc = st.getMapColor(lvl, pos);
            int c = mc == null || mc == MapColor.NONE ? 0xA9BCC6 : mc.col;
            return c == 0 ? 0xA9BCC6 : c;
        }

        private void record(int x, int y, int z, int col) {
            int cx = (x - x0) / r, cy = (y - y0) / r, cz = (z - z0) / r;
            int ti = cx + cz * W;
            if (y > topY[ti]) {
                topY[ti] = y;
                topCol[ti] = col;
            }
            int l = alongX ? cx : cz, depth = alongX ? z : x;
            int si = l + cy * (alongX ? W : D);
            if (depth < sideDepth[si]) {
                sideDepth[si] = depth;
                sideCol[si] = col;
            }
            int key = deckKey(x, y, z);
            if (key != Integer.MIN_VALUE) decks.computeIfAbsent(key, k -> new java.util.BitSet(W * D)).set(ti);
        }

        private int deckKey(int x, int y, int z) {
            if (spans == null) return Math.floorDiv(y, deckH);
            DeckLayout.Where w = layout.locate(dimFull, x + 0.5, y + 0.5, z + 0.5);
            if (w != null && w.kind().equals("ring")) return Integer.MIN_VALUE;   // les anneaux ont leur propre vue
            for (int i = 0; i < spans.size(); i++) if (y >= spans.get(i)[0] && y <= spans.get(i)[1]) return i;
            return Integer.MIN_VALUE;
        }

        void finish() {
            Map<Integer, Integer> pal = new HashMap<>();
            List<Integer> palette = new ArrayList<>();
            int n = W * D, L = alongX ? W : D;
            byte[] tc = new byte[n], ty = new byte[n];
            int blocks = 0;
            for (int i = 0; i < n; i++) {
                if (topY[i] == Integer.MIN_VALUE) continue;
                blocks++;
                tc[i] = (byte) (index(pal, palette, topCol[i]) + 1);
                ty[i] = (byte) Math.min(255, Math.max(1, (topY[i] - y0) / r + 1));
            }
            byte[] sc = new byte[L * H], sd = new byte[L * H];
            int short0 = alongX ? z0 : x0, shortSpan = Math.max(1, (alongX ? z1 - z0 : x1 - x0));
            for (int i = 0; i < L * H; i++) {
                if (sideDepth[i] == Integer.MAX_VALUE) continue;
                sc[i] = (byte) (index(pal, palette, sideCol[i]) + 1);
                sd[i] = (byte) Math.min(255, Math.max(1, 1 + (sideDepth[i] - short0) * 254 / shortSpan));
            }
            JsonObject h = new JsonObject();
            h.addProperty("dim", level.dimension().location().toString());
            h.addProperty("x0", x0); h.addProperty("y0", y0); h.addProperty("z0", z0);
            h.addProperty("x1", x1); h.addProperty("y1", y1); h.addProperty("z1", z1);
            h.addProperty("r", r);
            h.addProperty("w", W); h.addProperty("h", H); h.addProperty("d", D);
            h.addProperty("axis", alongX ? "x" : "z");
            h.addProperty("deckH", deckH);
            JsonArray p = new JsonArray();
            for (int c : palette) p.add(String.format(Locale.ROOT, "#%06x", c & 0xFFFFFF));
            h.add("palette", p);
            JsonObject top = new JsonObject();
            top.addProperty("col", rle(tc));
            top.addProperty("y", rle(ty));
            h.add("top", top);
            JsonObject side = new JsonObject();
            side.addProperty("col", rle(sc));
            side.addProperty("depth", rle(sd));
            h.add("side", side);
            JsonArray dk = new JsonArray();
            for (Map.Entry<Integer, java.util.BitSet> e : decks.entrySet()) {
                byte[] occ = new byte[n];
                java.util.BitSet bs = e.getValue();
                for (int i = bs.nextSetBit(0); i >= 0; i = bs.nextSetBit(i + 1)) occ[i] = 1;
                JsonObject d = new JsonObject();
                d.addProperty("y0", spans == null ? e.getKey() * deckH : spans.get(e.getKey())[0]);
                d.addProperty("y1", spans == null ? e.getKey() * deckH + deckH - 1 : spans.get(e.getKey())[1]);
                d.addProperty("occ", rle(occ));
                dk.add(d);
            }
            h.add("decks", dk);
            JsonObject msg = new JsonObject();
            msg.addProperty("type", "hull");
            msg.add("hull", h);
            MeridianService svc = MeridianService.get();
            MeridianLink link = svc == null ? null : svc.link();
            lastResult = new int[] {blocks, decks.size()};
            String size = String.format(Locale.ROOT, "%d × %d × %d blocs, %d colonnes, %d ponts, %d Ko", x1 - x0 + 1, y1 - y0 + 1, z1 - z0 + 1, blocks, decks.size(), msg.toString().length() / 1024);
            if (link == null) {
                source.sendFailure(Component.literal("[MERIDIAN] Scan terminé (" + size + ") mais la liaison est inactive : rien n'a été envoyé."));
                return;
            }
            link.send(msg);
            source.sendSuccess(() -> Component.literal("[MERIDIAN] Coque scannée et envoyée : " + size + ".").withStyle(ChatFormatting.AQUA), true);
        }

        private static int index(Map<Integer, Integer> pal, List<Integer> palette, int col) {
            Integer i = pal.get(col);
            if (i != null) return i;
            if (palette.size() >= 254) {
                // Palette pleine : couleur la plus proche.
                int best = 0, bd = Integer.MAX_VALUE;
                for (int k = 0; k < palette.size(); k++) {
                    int c = palette.get(k), dr = ((c >> 16) & 255) - ((col >> 16) & 255), dg = ((c >> 8) & 255) - ((col >> 8) & 255), db = (c & 255) - (col & 255);
                    int dd = dr * dr + dg * dg + db * db;
                    if (dd < bd) { bd = dd; best = k; }
                }
                pal.put(col, best);
                return best;
            }
            palette.add(col);
            pal.put(col, palette.size() - 1);
            return palette.size() - 1;
        }

        /** Codage par plages : suites (longueur 1–255, valeur), puis base64. */
        private static String rle(byte[] a) {
            ByteArrayOutputStream out = new ByteArrayOutputStream(a.length / 4 + 16);
            int i = 0;
            while (i < a.length) {
                byte v = a[i];
                int run = 1;
                while (i + run < a.length && a[i + run] == v && run < 255) run++;
                out.write(run);
                out.write(v);
                i += run;
            }
            return Base64.getEncoder().encodeToString(out.toByteArray());
        }
    }

    /* ------------------------------------------------------------ zone enregistrée */

    private static Store store(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Store::new, Store::load), "rebirth_hull");
    }

    public static final class Store extends SavedData {
        String dim = "minecraft:overworld";
        BlockPos min, max;

        static Store load(CompoundTag t, HolderLookup.Provider p) {
            Store s = new Store();
            s.dim = t.getString("dim").isEmpty() ? "minecraft:overworld" : t.getString("dim");
            s.min = NbtUtils.readBlockPos(t, "min").orElse(null);
            s.max = NbtUtils.readBlockPos(t, "max").orElse(null);
            if (s.min == null || s.max == null) s.min = s.max = null;
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider p) {
            t.putString("dim", dim);
            if (min != null) {
                t.put("min", NbtUtils.writeBlockPos(min));
                t.put("max", NbtUtils.writeBlockPos(max));
            }
            return t;
        }
    }

    private HullScanner() {}
}

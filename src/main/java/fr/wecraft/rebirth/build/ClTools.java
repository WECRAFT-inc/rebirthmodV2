package fr.wecraft.rebirth.build;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.command.RebirthCommand;
import fr.wecraft.rebirth.meridian.MeridianService;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Outils de nettoyage assisté par Claude.
 *
 *   /rebirth ClScan [pos1 pos2] [consigne…]   exporte la zone (sélection par défaut) dans rebirth-scans/*.rbscan.
 *                                             Le fichier est analysé par Claude, qui renvoie un plan *.rbplan.
 *   /rebirth ClClean <pos1> <pos2> [plan]     charge le plan le plus récent (ou celui nommé), garde seulement les
 *                                             modifications dans la zone, et les montre en aperçu.
 *   /rebirth ClClean appliquer | annuler | plans | rapport [plan]
 *   /rebirth ClRoom [nom…]                    détecte la pièce où vous êtes (air fermé par des blocs) ; avec un nom,
 *                                             l'enregistre et l'envoie au plan Meridian.
 *   /rebirth ClRoom zone [nom…]               idem, limité à la sélection pos1/pos2 (pièce ouverte ou immense).
 *   /rebirth ClRoom nommer <nom…> | liste | supprimer <nom…>
 *
 * Formats (voir tools/claude-clean/README.md) : gzip, en-tête "RBSCAN1\n"/"RBPLAN1\n", int longueur + JSON, puis données.
 */
public final class ClTools {
    private ClTools() {}

    static final long MAX_SCAN = 40_000_000L;
    static final int READ_BUDGET = 600_000;
    static final int ROOM_MAX = 2_000_000;
    static final int ROOM_RADIUS = 320;
    static final int ROOM_BUDGET = 200_000;

    private static ScanJob scan;
    private static RoomJob room;
    /** Pièce détectée en attente d'un nom, par joueur. */
    private static final Map<UUID, Detected> DETECTED = new HashMap<>();

    record Detected(ServerLevel level, LongOpenHashSet cells, long[] border, long until) {}

    static Path dir() throws IOException {
        Path d = FMLPaths.GAMEDIR.get().resolve("rebirth-scans");
        Files.createDirectories(d);
        return d;
    }

    /* =============================================================== commandes */

    private static final SuggestionProvider<CommandSourceStack> PLAN_FILES = (c, b) -> {
        try (Stream<Path> s = Files.list(dir())) {
            return SharedSuggestionProvider.suggest(s.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".rbplan")).map(n -> n.substring(0, n.length() - 7)), b);
        } catch (IOException e) { return b.buildFuture(); }
    };
    private static final SuggestionProvider<CommandSourceStack> ROOM_NAMES = (c, b) ->
            SharedSuggestionProvider.suggest(ClRooms.get(c.getSource().getServer()).all().stream().map(r -> r.name), b);

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("ClScan")
                        .executes(c -> cmdScan(c, null, null, ""))
                        .then(Commands.argument("pos1", BlockPosArgument.blockPos()).then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                .executes(c -> cmdScan(c, BlockPosArgument.getBlockPos(c, "pos1"), BlockPosArgument.getBlockPos(c, "pos2"), ""))
                                .then(Commands.argument("consigne", StringArgumentType.greedyString())
                                        .executes(c -> cmdScan(c, BlockPosArgument.getBlockPos(c, "pos1"), BlockPosArgument.getBlockPos(c, "pos2"), StringArgumentType.getString(c, "consigne")))))))
                .then(Commands.literal("ClClean")
                        .then(Commands.literal("appliquer").executes(c -> result(c, BuildSmoother.applyPending(c.getSource(), BuildSmoother.ownerOf(c.getSource())))))
                        .then(Commands.literal("annuler").executes(c -> result(c, BuildSmoother.undoLast(c.getSource(), BuildSmoother.ownerOf(c.getSource())))))
                        .then(Commands.literal("plans").executes(ClTools::cmdPlans))
                        .then(Commands.literal("rapport").executes(c -> cmdReport(c, null))
                                .then(Commands.argument("plan", StringArgumentType.word()).suggests(PLAN_FILES).executes(c -> cmdReport(c, StringArgumentType.getString(c, "plan")))))
                        .then(Commands.argument("pos1", BlockPosArgument.blockPos()).then(Commands.argument("pos2", BlockPosArgument.blockPos())
                                .executes(c -> cmdClean(c, null))
                                .then(Commands.argument("plan", StringArgumentType.word()).suggests(PLAN_FILES)
                                        .executes(c -> cmdClean(c, StringArgumentType.getString(c, "plan")))))))
                .then(Commands.literal("ClRoom")
                        .executes(c -> cmdRoom(c, false, null))
                        .then(Commands.literal("zone").executes(c -> cmdRoom(c, true, null))
                                .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> cmdRoom(c, true, StringArgumentType.getString(c, "nom")))))
                        .then(Commands.literal("nommer").then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> cmdName(c, StringArgumentType.getString(c, "nom")))))
                        .then(Commands.literal("liste").executes(ClTools::cmdList))
                        .then(Commands.literal("supprimer").then(Commands.argument("nom", StringArgumentType.greedyString()).suggests(ROOM_NAMES)
                                .executes(c -> cmdDelete(c, StringArgumentType.getString(c, "nom")))))
                        .then(Commands.argument("nom", StringArgumentType.greedyString()).executes(c -> cmdRoom(c, false, StringArgumentType.getString(c, "nom"))))));
    }

    private static int result(CommandContext<CommandSourceStack> c, String err) { return err == null ? 1 : say(c, err, true); }

    static int say(CommandContext<CommandSourceStack> c, String msg, boolean error) {
        Component m = Component.literal("[CLAUDE] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.LIGHT_PURPLE);
        if (error) c.getSource().sendFailure(m); else c.getSource().sendSuccess(() -> m, false);
        return error ? 0 : 1;
    }

    static void tell(CommandSourceStack src, Component m) { try { src.sendSystemMessage(m); } catch (Exception ignored) {} }

    static MutableComponent copyable(String text) {
        return Component.literal(text).withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, text))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("Cliquer pour copier"))));
    }

    static BlockPos[] box(CommandContext<CommandSourceStack> c, BlockPos a, BlockPos b) {
        if (a == null) {
            BlockPos[] sel = RebirthCommand.selection(c.getSource());
            if (sel == null || sel[0] == null || sel[1] == null) return null;
            a = sel[0]; b = sel[1];
        }
        ServerLevel l = c.getSource().getLevel();
        return new BlockPos[] {
                new BlockPos(Math.min(a.getX(), b.getX()), Math.max(l.getMinBuildHeight(), Math.min(a.getY(), b.getY())), Math.min(a.getZ(), b.getZ())),
                new BlockPos(Math.max(a.getX(), b.getX()), Math.min(l.getMaxBuildHeight() - 1, Math.max(a.getY(), b.getY())), Math.max(a.getZ(), b.getZ()))};
    }

    /* ================================================================ ClScan */

    private static int cmdScan(CommandContext<CommandSourceStack> c, BlockPos a, BlockPos b, String note) {
        if (scan != null) return say(c, "Un scan est déjà en cours (" + scan.progress() + " %).", true);
        BlockPos[] bx = box(c, a, b);
        if (bx == null) return say(c, "Indiquez la zone : /rebirth ClScan <pos1> <pos2> [consigne], ou sélectionnez-la avec /rebirth lisser pos1 / pos2.", true);
        long vol = (long) (bx[1].getX() - bx[0].getX() + 1) * (bx[1].getY() - bx[0].getY() + 1) * (bx[1].getZ() - bx[0].getZ() + 1);
        if (vol > MAX_SCAN) return say(c, String.format(Locale.ROOT, "Zone trop grande (%,d blocs, maximum %,d).", vol, MAX_SCAN), true);
        scan = new ScanJob(c.getSource().getLevel(), bx[0], bx[1], note, c.getSource());
        return say(c, String.format(Locale.ROOT, "Scan de %,d blocs lancé…", vol), false);
    }

    private static final class ScanJob {
        final ServerLevel level; final BlockPos min; final String note; final CommandSourceStack src;
        final int sx, sy, sz, cx0, cz0, cx1, cz1, secY0, secY1;
        final char[] grid;
        final List<BlockState> palette = new ArrayList<>();
        final Map<BlockState, Character> index = new IdentityHashMap<>();
        int cx, cz;
        CompletableFuture<String> writing;

        ScanJob(ServerLevel level, BlockPos min, BlockPos max, String note, CommandSourceStack src) {
            this.level = level; this.min = min; this.note = note == null ? "" : note; this.src = src;
            sx = max.getX() - min.getX() + 1; sy = max.getY() - min.getY() + 1; sz = max.getZ() - min.getZ() + 1;
            grid = new char[sx * sy * sz];
            palette.add(Blocks.AIR.defaultBlockState());
            cx0 = min.getX() >> 4; cz0 = min.getZ() >> 4; cx1 = max.getX() >> 4; cz1 = max.getZ() >> 4;
            secY0 = min.getY() >> 4; secY1 = max.getY() >> 4;
            cx = cx0; cz = cz0;
        }

        int progress() {
            int total = (cx1 - cx0 + 1) * (cz1 - cz0 + 1), done = (cx - cx0) * (cz1 - cz0 + 1) + (cz - cz0);
            return writing != null ? 100 : (int) (100L * done / Math.max(1, total));
        }

        void step() {
            if (writing != null) {
                if (!writing.isDone()) return;
                String r;
                try { r = writing.join(); } catch (Exception e) { r = "!" + e.getMessage(); }
                if (r.startsWith("!")) tell(src, Component.literal("[CLAUDE] Écriture du scan impossible : " + r.substring(1)).withStyle(ChatFormatting.RED));
                else tell(src, Component.literal("[CLAUDE] Scan prêt : ").withStyle(ChatFormatting.LIGHT_PURPLE).append(copyable(r))
                        .append(Component.literal("\nEnvoyez ce fichier à Claude. Quand il vous rend un fichier .rbplan, déposez-le dans le même dossier puis lancez /rebirth ClClean <pos1> <pos2>.").withStyle(ChatFormatting.GRAY)));
                scan = null;
                return;
            }
            int budget = READ_BUDGET;
            while (budget > 0) {
                if (cx > cx1) { startWrite(); return; }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int sY = Math.max(secY0, level.getMinSection()); sY <= Math.min(secY1, level.getMaxSection() - 1); sY++) {
                    LevelChunkSection sec = chunk.getSection(chunk.getSectionIndexFromSectionY(sY));
                    if (sec == null || sec.hasOnlyAir()) { budget -= 16; continue; }
                    int bx0 = Math.max(min.getX(), cx << 4), bx1 = Math.min(min.getX() + sx - 1, (cx << 4) + 15);
                    int bz0 = Math.max(min.getZ(), cz << 4), bz1 = Math.min(min.getZ() + sz - 1, (cz << 4) + 15);
                    int by0 = Math.max(min.getY(), sY << 4), by1 = Math.min(min.getY() + sy - 1, (sY << 4) + 15);
                    BlockState last = null; char lastId = 0;
                    for (int y = by0; y <= by1; y++)
                        for (int z = bz0; z <= bz1; z++)
                            for (int x = bx0; x <= bx1; x++) {
                                BlockState st = sec.getBlockState(x & 15, y & 15, z & 15);
                                char id;
                                if (st == last) id = lastId;
                                else { id = st.isAir() ? 0 : idOf(st); last = st; lastId = id; }
                                grid[((y - min.getY()) * sz + (z - min.getZ())) * sx + (x - min.getX())] = id;
                            }
                    budget -= (bx1 - bx0 + 1) * (by1 - by0 + 1) * (bz1 - bz0 + 1);
                }
                if (++cz > cz1) { cz = cz0; cx++; }
            }
        }

        char idOf(BlockState st) {
            Character c = index.get(st);
            if (c != null) return c;
            if (palette.size() >= Character.MAX_VALUE) throw new IllegalStateException("trop de types de blocs");
            char id = (char) palette.size();
            palette.add(st); index.put(st, id);
            return id;
        }

        void startWrite() {
            JsonObject h = new JsonObject();
            String id = "scan-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
            h.addProperty("format", "rbscan/1");
            h.addProperty("id", id);
            h.addProperty("note", note);
            h.addProperty("dim", level.dimension().location().toString());
            h.add("min", arr(min.getX(), min.getY(), min.getZ()));
            h.add("size", arr(sx, sy, sz));
            h.addProperty("order", "x fastest, then z, then y");
            JsonArray pal = new JsonArray(), full = new JsonArray(), be = new JsonArray();
            for (BlockState st : palette) {
                pal.add(BlockStateParser.serialize(st));
                boolean f;
                try { f = !st.isAir() && st.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); } catch (Exception e) { f = false; }
                full.add(f);
                be.add(st.hasBlockEntity());
            }
            h.add("palette", pal); h.add("full", full); h.add("blockEntity", be);
            if (src.getEntity() != null) h.add("scannedFrom", arr((int) src.getPosition().x, (int) src.getPosition().y, (int) src.getPosition().z));
            JsonArray rooms = new JsonArray();
            for (ClRooms.Room r : ClRooms.get(level.getServer()).all()) {
                if (!r.dim.equals(level.dimension().location().toString())) continue;
                JsonObject o = new JsonObject();
                o.addProperty("id", r.id); o.addProperty("name", r.name);
                o.add("min", arr(r.minX, r.minY, r.minZ)); o.add("max", arr(r.maxX, r.maxY, r.maxZ));
                rooms.add(o);
            }
            h.add("rooms", rooms);
            final char[] g = grid;
            writing = CompletableFuture.supplyAsync(() -> {
                try {
                    Path f = dir().resolve(id + ".rbscan");
                    try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(f), 1 << 16)))) {
                        byte[] hb = h.toString().getBytes(StandardCharsets.UTF_8);
                        out.write("RBSCAN1\n".getBytes(StandardCharsets.US_ASCII));
                        out.writeInt(hb.length);
                        out.write(hb);
                        int i = 0;
                        while (i < g.length) {                       // RLE : (identifiant, longueur) en varints
                            char v = g[i]; int j = i + 1;
                            while (j < g.length && g[j] == v) j++;
                            varint(out, v); varint(out, j - i);
                            i = j;
                        }
                    }
                    return f.toAbsolutePath().toString();
                } catch (IOException e) { return "!" + e.getMessage(); }
            });
        }
    }

    static JsonArray arr(int... v) { JsonArray a = new JsonArray(); for (int x : v) a.add(x); return a; }

    static void varint(DataOutputStream out, int v) throws IOException {
        while ((v & ~0x7F) != 0) { out.writeByte((v & 0x7F) | 0x80); v >>>= 7; }
        out.writeByte(v);
    }

    static int readVarint(DataInputStream in) throws IOException {
        int v = 0, shift = 0, b;
        do { b = in.readUnsignedByte(); v |= (b & 0x7F) << shift; shift += 7; } while ((b & 0x80) != 0);
        return v;
    }

    /* =============================================================== ClClean */

    record LoadedPlan(String name, JsonObject header, List<BlockState> palette, int[] xyz, int[] pal) {}

    static Path findPlan(String name) throws IOException {
        Path d = dir();
        if (name != null) {
            Path p = d.resolve(name.endsWith(".rbplan") ? name : name + ".rbplan");
            return Files.exists(p) ? p : null;
        }
        try (Stream<Path> s = Files.list(d)) {
            return s.filter(p -> p.toString().endsWith(".rbplan"))
                    .max(Comparator.comparingLong(p -> { try { return Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0L; } }))
                    .orElse(null);
        }
    }

    static LoadedPlan loadPlan(Path f) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(f), 1 << 16)))) {
            byte[] magic = new byte[8];
            in.readFully(magic);
            if (!new String(magic, StandardCharsets.US_ASCII).equals("RBPLAN1\n")) throw new IOException("ce n'est pas un plan Rebirth (.rbplan)");
            byte[] hb = new byte[in.readInt()];
            in.readFully(hb);
            JsonObject h = JsonParser.parseString(new String(hb, StandardCharsets.UTF_8)).getAsJsonObject();
            List<BlockState> palette = new ArrayList<>();
            List<String> bad = new ArrayList<>();
            for (var e : h.getAsJsonArray("palette")) {
                String s = e.getAsString();
                try { palette.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState()); }
                catch (Exception ex) { bad.add(s); palette.add(null); }
            }
            if (!bad.isEmpty()) throw new IOException("blocs inconnus dans ce plan : " + String.join(", ", bad.subList(0, Math.min(5, bad.size()))));
            int n = h.get("count").getAsInt();
            int[] xyz = new int[n * 3], pal = new int[n];
            for (int i = 0; i < n; i++) {
                xyz[i * 3] = in.readInt(); xyz[i * 3 + 1] = in.readInt(); xyz[i * 3 + 2] = in.readInt();
                pal[i] = readVarint(in);
                if (pal[i] >= palette.size()) throw new IOException("plan corrompu (index de bloc " + pal[i] + ")");
            }
            String name = f.getFileName().toString().replace(".rbplan", "");
            return new LoadedPlan(name, h, palette, xyz, pal);
        }
    }

    private static int cmdClean(CommandContext<CommandSourceStack> c, String planName) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        if (BuildSmoother.busy()) return say(c, "Un travail de lissage ou d'application est déjà en cours.", true);
        BlockPos[] bx = box(c, BlockPosArgument.getBlockPos(c, "pos1") , BlockPosArgument.getBlockPos(c, "pos2"));
        LoadedPlan lp;
        try {
            Path f = findPlan(planName);
            if (f == null) return say(c, planName == null ? "Aucun plan (.rbplan) dans rebirth-scans. Lancez /rebirth ClScan, envoyez le scan à Claude puis déposez son plan dans ce dossier."
                    : "Plan introuvable : " + planName, true);
            lp = loadPlan(f);
        } catch (Exception e) {
            return say(c, "Lecture du plan impossible : " + e.getMessage(), true);
        }
        String dim = lp.header().has("dim") ? lp.header().get("dim").getAsString() : c.getSource().getLevel().dimension().location().toString();
        ServerLevel level = c.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim)));
        if (level == null) return say(c, "Dimension du plan introuvable : " + dim, true);
        if (level != c.getSource().getLevel()) return say(c, "Ce plan concerne la dimension " + dim + " : placez-vous-y.", true);
        LongArrayList pos = new LongArrayList();
        List<BlockState> after = new ArrayList<>();
        int n = lp.pal().length, outside = 0;
        for (int i = 0; i < n; i++) {
            int x = lp.xyz()[i * 3], y = lp.xyz()[i * 3 + 1], z = lp.xyz()[i * 3 + 2];
            if (x < bx[0].getX() || y < bx[0].getY() || z < bx[0].getZ() || x > bx[1].getX() || y > bx[1].getY() || z > bx[1].getZ()) { outside++; continue; }
            pos.add(BlockPos.asLong(x, y, z));
            after.add(lp.palette().get(lp.pal()[i]));
        }
        if (pos.isEmpty()) return say(c, String.format(Locale.ROOT, "Le plan « %s » ne modifie rien dans cette zone (%,d modifications ailleurs).", lp.name(), outside), true);
        BuildSmoother.Plan p = new BuildSmoother.Plan(level, pos.toLongArray(), new BlockState[pos.size()], after.toArray(new BlockState[0]));
        showReport(c.getSource(), lp, 6);
        if (outside > 0) tell(c.getSource(), Component.literal(String.format(Locale.ROOT, "[CLAUDE] %,d modifications du plan sont hors de cette zone et ne sont pas incluses.", outside)).withStyle(ChatFormatting.GRAY));
        BuildSmoother.offer(c.getSource(), BuildSmoother.ownerOf(c.getSource()), p, "CLAUDE · " + lp.name(), "/rebirth ClClean appliquer", "/rebirth ClClean annuler");
        return 1;
    }

    private static void showReport(CommandSourceStack src, LoadedPlan lp, int maxLines) {
        JsonObject h = lp.header();
        if (h.has("title")) tell(src, Component.literal("[CLAUDE] " + h.get("title").getAsString()).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        if (!h.has("report")) return;
        JsonArray r = h.getAsJsonArray("report");
        for (int i = 0; i < Math.min(maxLines, r.size()); i++) tell(src, Component.literal(" • " + r.get(i).getAsString()).withStyle(ChatFormatting.GRAY));
        if (r.size() > maxLines) tell(src, Component.literal(" … " + (r.size() - maxLines) + " lignes de plus : /rebirth ClClean rapport " + lp.name()).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static int cmdReport(CommandContext<CommandSourceStack> c, String name) {
        try {
            Path f = findPlan(name);
            if (f == null) return say(c, "Aucun plan trouvé.", true);
            showReport(c.getSource(), loadPlan(f), 200);
            return 1;
        } catch (Exception e) { return say(c, "Lecture du plan impossible : " + e.getMessage(), true); }
    }

    private static int cmdPlans(CommandContext<CommandSourceStack> c) {
        try (Stream<Path> s = Files.list(dir())) {
            List<Path> files = s.filter(p -> p.toString().endsWith(".rbplan") || p.toString().endsWith(".rbscan")).sorted().toList();
            say(c, "Dossier : " + dir().toAbsolutePath(), false);
            if (files.isEmpty()) return say(c, "Aucun scan ni plan.", false);
            for (Path p : files) tell(c.getSource(), Component.literal(String.format(Locale.ROOT, " %s  (%,d Ko)", p.getFileName(), Files.size(p) / 1024)).withStyle(ChatFormatting.GRAY));
            return files.size();
        } catch (IOException e) { return say(c, e.getMessage(), true); }
    }

    /* ================================================================ ClRoom */

    private static int cmdRoom(CommandContext<CommandSourceStack> c, boolean useZone, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer pl = c.getSource().getPlayerOrException();
        if (room != null) return say(c, "Une détection est déjà en cours.", true);
        BlockPos[] bx = null;
        if (useZone) {
            bx = box(c, null, null);
            if (bx == null) return say(c, "Sélectionnez d'abord la zone avec /rebirth lisser pos1 et pos2.", true);
        }
        ServerLevel level = pl.serverLevel();
        BlockPos start = pl.blockPosition();
        if (!passable(level, start)) start = start.above();
        if (!passable(level, start)) return say(c, "Vous êtes dans un bloc plein : placez-vous dans l'air de la pièce.", true);
        room = new RoomJob(level, start, bx, name, c.getSource(), pl.getUUID());
        return say(c, "Détection de la pièce…", false);
    }

    static boolean passable(ServerLevel level, BlockPos p) {
        BlockState st = level.getBlockState(p);
        return st.isAir() || st.getCollisionShape(level, p).isEmpty();
    }

    private static final class RoomJob {
        final ServerLevel level; final BlockPos start; final BlockPos[] box; final String name; final CommandSourceStack src; final UUID owner;
        final LongOpenHashSet seen = new LongOpenHashSet();
        final LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long farthest; double farthestD;
        boolean leak;

        RoomJob(ServerLevel level, BlockPos start, BlockPos[] box, String name, CommandSourceStack src, UUID owner) {
            this.level = level; this.start = start; this.box = box; this.name = name; this.src = src; this.owner = owner;
            seen.add(start.asLong()); queue.enqueue(start.asLong()); farthest = start.asLong();
        }

        void step() {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(), n = new BlockPos.MutableBlockPos();
            int budget = ROOM_BUDGET;
            while (!queue.isEmpty() && budget-- > 0) {
                p.set(queue.dequeueLong());
                for (Direction d : Direction.values()) {
                    n.setWithOffset(p, d);
                    long l = n.asLong();
                    if (seen.contains(l)) continue;
                    if (box != null && (n.getX() < box[0].getX() || n.getY() < box[0].getY() || n.getZ() < box[0].getZ()
                            || n.getX() > box[1].getX() || n.getY() > box[1].getY() || n.getZ() > box[1].getZ())) continue;
                    if (n.getY() < level.getMinBuildHeight() || n.getY() >= level.getMaxBuildHeight()) { leak = true; continue; }
                    if (!passable(level, n)) continue;
                    double dist = n.distSqr(start);
                    if (dist > (double) ROOM_RADIUS * ROOM_RADIUS) { leak = true; farthest = l; continue; }
                    if (dist > farthestD) { farthestD = dist; farthest = l; }
                    seen.add(l); queue.enqueue(l);
                    if (seen.size() > ROOM_MAX) { leak = true; queue.clear(); break; }
                }
            }
            if (!queue.isEmpty()) return;
            room = null;
            if (leak) {
                BlockPos f = BlockPos.of(farthest);
                tell(src, Component.literal(String.format(Locale.ROOT,
                        "[CLAUDE] La pièce n'est pas fermée : l'air continue au-delà de %,d blocs ou vers l'extérieur (point atteint le plus loin : %s). "
                        + "Fermez les portes, ou sélectionnez les limites de la pièce avec /rebirth lisser pos1 / pos2 puis lancez /rebirth ClRoom zone %s",
                        seen.size(), f.toShortString(), name == null ? "<nom>" : name)).withStyle(ChatFormatting.RED));
                return;
            }
            LongArrayList border = new LongArrayList();
            for (LongIterator it = seen.iterator(); it.hasNext();) {
                long l = it.nextLong();
                for (Direction d : Direction.values()) if (!seen.contains(BlockPos.offset(l, d))) { border.add(l); break; }
            }
            Detected det = new Detected(level, seen, border.toLongArray(), level.getServer().getTickCount() + 20L * 45);
            DETECTED.put(owner, det);
            int[] b = bounds(seen);
            String dims = String.format(Locale.ROOT, "%,d blocs d'air, %d × %d × %d", seen.size(), b[3] - b[0] + 1, b[4] - b[1] + 1, b[5] - b[2] + 1);
            if (name != null) { save(src, owner, name); return; }
            tell(src, Component.literal("[CLAUDE] Pièce détectée : " + dims + ". Contour en violet pendant 45 s. ").withStyle(ChatFormatting.LIGHT_PURPLE)
                    .append(Component.literal("[nommer]").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/rebirth ClRoom nommer ")))));
        }
    }

    static int[] bounds(LongOpenHashSet cells) {
        int[] b = {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
        for (LongIterator it = cells.iterator(); it.hasNext();) {
            long l = it.nextLong();
            int x = BlockPos.getX(l), y = BlockPos.getY(l), z = BlockPos.getZ(l);
            b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], y); b[2] = Math.min(b[2], z);
            b[3] = Math.max(b[3], x); b[4] = Math.max(b[4], y); b[5] = Math.max(b[5], z);
        }
        return b;
    }

    private static int cmdName(CommandContext<CommandSourceStack> c, String name) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        UUID owner = c.getSource().getPlayerOrException().getUUID();
        if (!DETECTED.containsKey(owner)) return say(c, "Détectez d'abord la pièce : /rebirth ClRoom (placez-vous dedans).", true);
        return save(c.getSource(), owner, name) ? 1 : 0;
    }

    private static boolean save(CommandSourceStack src, UUID owner, String name) {
        Detected det = DETECTED.remove(owner);
        if (det == null) return false;
        name = name.trim();
        if (name.isEmpty() || name.length() > 40) { tell(src, Component.literal("[CLAUDE] Le nom doit faire entre 1 et 40 caractères.").withStyle(ChatFormatting.RED)); return false; }
        ClRooms.Room r = ClRooms.get(src.getServer()).put(name, det.level().dimension().location().toString(), det.cells());
        MeridianService svc = MeridianService.get();
        if (svc != null) svc.resync();
        tell(src, Component.literal(String.format(Locale.ROOT, "[CLAUDE] Pièce « %s » enregistrée (%,d blocs, identifiant %s) et envoyée au plan Meridian.", r.name, r.volume(), r.id))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        return true;
    }

    private static int cmdList(CommandContext<CommandSourceStack> c) {
        Collection<ClRooms.Room> all = ClRooms.get(c.getSource().getServer()).all();
        if (all.isEmpty()) return say(c, "Aucune pièce nommée.", false);
        for (ClRooms.Room r : all)
            tell(c.getSource(), Component.literal(String.format(Locale.ROOT, " %s  (%,d blocs, %d %d %d → %d %d %d)", r.name, r.volume(), r.minX, r.minY, r.minZ, r.maxX, r.maxY, r.maxZ)).withStyle(ChatFormatting.GRAY));
        return all.size();
    }

    private static int cmdDelete(CommandContext<CommandSourceStack> c, String name) {
        if (!ClRooms.get(c.getSource().getServer()).delete(name)) return say(c, "Pièce inconnue : " + name, true);
        MeridianService svc = MeridianService.get();
        if (svc != null) svc.resync();
        return say(c, "Pièce « " + name + " » supprimée.", false);
    }

    /* ================================================================== boucle */

    private static final DustParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.75f, 0.35f, 1f), 1.4f);

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        try {
            if (scan != null) scan.step();
            if (room != null) room.step();
        } catch (Exception ex) {
            RebirthMod.LOGGER.error("Outil Claude interrompu", ex);
            CommandSourceStack src = scan != null ? scan.src : room != null ? room.src : null;
            if (src != null) tell(src, Component.literal("[CLAUDE] Erreur : " + ex.getMessage()).withStyle(ChatFormatting.RED));
            scan = null; room = null;
        }
        MinecraftServer server = e.getServer();
        if (server.getTickCount() % 10 != 0 || DETECTED.isEmpty()) return;
        DETECTED.entrySet().removeIf(en -> server.getTickCount() > en.getValue().until());
        for (Map.Entry<UUID, Detected> en : DETECTED.entrySet()) {
            ServerPlayer pl = server.getPlayerList().getPlayer(en.getKey());
            if (pl == null || pl.serverLevel() != en.getValue().level()) continue;
            int shown = 0;
            for (long l : en.getValue().border()) {
                double x = BlockPos.getX(l) + 0.5, y = BlockPos.getY(l) + 0.5, z = BlockPos.getZ(l) + 0.5;
                if (pl.distanceToSqr(x, y, z) > 48 * 48) continue;
                en.getValue().level().sendParticles(pl, VIOLET, true, x, y, z, 1, 0, 0, 0, 0);
                if (++shown >= 2500) break;
            }
        }
    }
}

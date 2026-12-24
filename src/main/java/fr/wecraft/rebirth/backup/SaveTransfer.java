package fr.wecraft.rebirth.backup;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.logging.LogUtils;
import fr.wecraft.rebirth.ship.ShipPlacement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Stream;

/**
 * Sauvegarde du mod hors du dossier du monde, en deux fichiers :
 * <ul>
 *   <li><b>config.dat</b> : toutes les données Rebirth du monde (pièces nommées, compartiments, sections, ponts, calage
 *   du vaisseau, réserves, réseau électrique, portes, éjection, avaries, navigation, écrans, diffusion, gravité…) et
 *   les réglages de chaque bloc Rebirth du vaisseau (portes, lecteurs, bouches, panneaux, machines…) ;</li>
 *   <li><b>joueurs.dat</b> : chaque joueur tel quel (inventaire, position, santé localisée, équipement Rebirth,
 *   menottes et usure, identité, fiche, écusson, SAFELINE…) et les données Rebirth liées aux joueurs
 *   (identités connues, comptes des ordinateurs).</li>
 * </ul>
 * L'import se prépare par commande (ou en posant les fichiers dans rebirth-sauvegardes/a-appliquer) et s'applique au
 * démarrage suivant du serveur, avant le chargement du monde : un monde neuf reprend donc là où l'ancien s'était arrêté.
 * Les réglages des blocs sont appliqués dès que leur tronçon de monde est chargé, si le bloc est bien là.
 */
public final class SaveTransfer {
    private static final Logger LOG = LogUtils.getLogger();
    public static final String DIR = "rebirth-sauvegardes", PENDING = "a-appliquer";
    /** Données liées aux joueurs (le reste va dans la config). */
    private static final Set<String> PLAYER_DATA = Set.of("rebirth_identity", "rebirth_computer_accounts", "rebirth_eco", "rebirth_social", "rebirth_parcels", "rebirth_staff");
    private static final int VERSION = 1;

    private SaveTransfer() {}

    static Path root(MinecraftServer srv) { return srv.getServerDirectory().resolve(DIR); }

    private static Path dataDir(MinecraftServer srv, ResourceKey<Level> dim) {
        return DimensionType.getStorageFolder(dim, srv.getWorldPath(LevelResource.ROOT)).resolve("data");
    }

    /* ================================================================ export */

    /** Écrit config.dat ou joueurs.dat dans un dossier daté ; renvoie un résumé lisible. */
    public static String export(MinecraftServer srv, boolean config, boolean players) throws IOException {
        srv.getPlayerList().saveAll();
        srv.saveEverything(true, false, true);
        Path out = root(srv).resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH'h'mm")));
        Files.createDirectories(out);
        StringBuilder sum = new StringBuilder("Dossier : " + srv.getServerDirectory().relativize(out) + "\n");
        if (config) {
            CompoundTag t = base(srv);
            int[] n = {0};
            t.put("data", savedData(srv, name -> !PLAYER_DATA.contains(name), n));
            int blocks = blocks(srv, t);
            NbtIo.writeCompressed(t, out.resolve("config.dat"));
            sum.append("config.dat : ").append(n[0]).append(" fichier(s) de données, ").append(blocks < 0 ? "aucun" : String.valueOf(blocks)).append(" bloc(s) Rebirth réglé(s), ").append(t.getList("entities", Tag.TAG_COMPOUND).size()).append(" entité(s).\n");
            if (blocks < 0) sum.append("  Vaisseau non calé : réglages des blocs non exportés (faites /rebirth vaisseau caler).\n");
        }
        if (players) {
            CompoundTag t = base(srv);
            int[] n = {0};
            t.put("data", savedData(srv, PLAYER_DATA::contains, n));
            CompoundTag ps = new CompoundTag();
            Path pd = srv.getWorldPath(LevelResource.PLAYER_DATA_DIR);
            if (Files.isDirectory(pd)) try (Stream<Path> s = Files.list(pd)) {
                for (Path f : (Iterable<Path>) s.filter(f -> f.getFileName().toString().endsWith(".dat"))::iterator) {
                    String uuid = f.getFileName().toString().replace(".dat", "");
                    try { UUID.fromString(uuid); } catch (IllegalArgumentException e) { continue; }
                    CompoundTag p = new CompoundTag();
                    p.put("nbt", NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()));
                    srv.getProfileCache().get(UUID.fromString(uuid)).ifPresent(g -> p.putString("name", g.getName()));
                    ps.put(uuid, p);
                }
            }
            t.put("players", ps);
            NbtIo.writeCompressed(t, out.resolve("joueurs.dat"));
            sum.append("joueurs.dat : ").append(ps.size()).append(" joueur(s), ").append(n[0]).append(" fichier(s) de données liées aux joueurs.\n");
        }
        return sum.toString();
    }

    private static CompoundTag base(MinecraftServer srv) {
        CompoundTag t = new CompoundTag();
        t.putInt("version", VERSION);
        t.putString("date", LocalDateTime.now().toString());
        AABB box = ShipPlacement.box(srv);
        if (box != null) t.putString("ship", String.format(Locale.ROOT, "%.0f %.0f %.0f", box.minX, box.minY, box.minZ));
        ShipPlacement pl = ShipPlacement.get(srv);
        if (pl.set) t.putIntArray("origin", new int[]{pl.x, pl.y, pl.z});
        return t;
    }

    /** Fichiers rebirth*.dat des dossiers data de chaque dimension. */
    private static CompoundTag savedData(MinecraftServer srv, java.util.function.Predicate<String> keep, int[] n) throws IOException {
        CompoundTag dims = new CompoundTag();
        for (ServerLevel l : srv.getAllLevels()) {
            Path dir = dataDir(srv, l.dimension());
            if (!Files.isDirectory(dir)) continue;
            CompoundTag d = new CompoundTag();
            try (Stream<Path> s = Files.list(dir)) {
                for (Path f : (Iterable<Path>) s::iterator) {
                    String fn = f.getFileName().toString();
                    if (!fn.startsWith("rebirth") || !fn.endsWith(".dat")) continue;
                    String name = fn.substring(0, fn.length() - 4);
                    if (!keep.test(name)) continue;
                    d.put(name, NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()));
                    n[0]++;
                }
            }
            if (!d.isEmpty()) dims.put(l.dimension().location().toString(), d);
        }
        return dims;
    }

    /** Réglages de chaque bloc Rebirth chargé dans l'enveloppe du vaisseau. -1 si le vaisseau n'est pas calé. */
    private static int blocks(MinecraftServer srv, CompoundTag t) {
        AABB box = ShipPlacement.box(srv);
        ListTag list = new ListTag();
        if (box == null) { t.put("blocks", list); return -1; }
        for (ServerLevel l : srv.getAllLevels()) {
            for (int cx = ((int) Math.floor(box.minX)) >> 4; cx <= ((int) Math.floor(box.maxX)) >> 4; cx++)
                for (int cz = ((int) Math.floor(box.minZ)) >> 4; cz <= ((int) Math.floor(box.maxZ)) >> 4; cz++) {
                    LevelChunk ch = l.getChunkSource().getChunkNow(cx, cz);
                    if (ch == null) continue;
                    for (BlockEntity be : ch.getBlockEntities().values()) {
                        ResourceLocation type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
                        if (type == null || !"rebirth".equals(type.getNamespace())) continue;
                        CompoundTag e = new CompoundTag();
                        e.putString("dim", l.dimension().location().toString());
                        e.putLong("pos", be.getBlockPos().asLong());
                        e.putString("block", BuiltInRegistries.BLOCK.getKey(be.getBlockState().getBlock()).toString());
                        e.put("nbt", be.saveWithFullMetadata(l.registryAccess()));
                        list.add(e);
                    }
                }
        }
        t.put("blocks", list);
        // Entités Rebirth du vaisseau (corps, housses, etc.) : recréées à l'import si elles n'existent pas
        ListTag ents = new ListTag();
        for (ServerLevel l : srv.getAllLevels())
            for (net.minecraft.world.entity.Entity en : l.getEntities((net.minecraft.world.entity.Entity) null, box, x -> {
                ResourceLocation k = BuiltInRegistries.ENTITY_TYPE.getKey(x.getType());
                return k != null && "rebirth".equals(k.getNamespace()) && !(x instanceof net.minecraft.world.entity.player.Player);
            })) {
                CompoundTag n = new CompoundTag();
                if (!en.save(n)) continue;
                CompoundTag e = new CompoundTag();
                e.putString("dim", l.dimension().location().toString());
                e.putLong("pos", en.blockPosition().asLong());
                e.putString("entity", "");
                e.put("nbt", n);
                ents.add(e);
            }
        t.put("entities", ents);
        return list.size();
    }

    /* ================================================================ import */

    private static final String OFFSET = "decalage.txt";

    /** Origine du vaisseau au moment de l'export (coin du schematic), ou null si le vaisseau n'était pas calé. */
    private static int[] origin(CompoundTag t) {
        if (t.getIntArray("origin").length == 3) return t.getIntArray("origin");
        CompoundTag dims = t.getCompound("data");
        for (String d : dims.getAllKeys()) {
            CompoundTag p = dims.getCompound(d).getCompound("rebirth_ship_placement").getCompound("data");
            if (p.getBoolean("set") || p.contains("x")) return new int[]{p.getInt("x"), p.getInt("y"), p.getInt("z")};
        }
        String[] w = t.getString("ship").split(" ");       // anciens exports : seul le coin de l'enveloppe est connu
        var hull = fr.wecraft.rebirth.ship.ShipHull.meridian();
        if (w.length != 3 || hull == null) return null;
        AABB z = hull.box(0, 0, 0);
        return new int[]{(int) Math.round(Double.parseDouble(w[0]) - z.minX), (int) Math.round(Double.parseDouble(w[1]) - z.minY), (int) Math.round(Double.parseDouble(w[2]) - z.minZ)};
    }

    /** Vaisseau recollé ailleurs et déjà calé : le décalage est noté à côté des fichiers préparés. */
    static String autoOffset(MinecraftServer srv, String folder) {
        try {
            ShipPlacement now = ShipPlacement.get(srv);
            int[] o = null;
            for (String f : new String[]{"config.dat", "joueurs.dat"}) { Path p = root(srv).resolve(folder).resolve(f); if (o == null && Files.isRegularFile(p)) o = origin(NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap())); }
            if (!now.set || o == null || (now.x == o[0] && now.y == o[1] && now.z == o[2])) return null;
            String v = (now.x - o[0]) + " " + (now.y - o[1]) + " " + (now.z - o[2]);
            Files.writeString(root(srv).resolve(PENDING).resolve(OFFSET), v);
            return v;
        } catch (IOException | RuntimeException e) { LOG.warn("[Rebirth] Décalage de la sauvegarde non calculé", e); return null; }
    }

    /** Décale tout le contenu d'un fichier selon decalage.txt (dx dy dz), s'il est présent. */
    private static void shift(CompoundTag t, Path pend) throws IOException {
        Path f = pend.resolve(OFFSET);
        if (!Files.isRegularFile(f)) return;
        String[] w = Files.readString(f).trim().split("[ ,;]+");
        int[] o = origin(t); var hull = fr.wecraft.rebirth.ship.ShipHull.meridian();
        if (w.length != 3 || o == null || hull == null) { LOG.error("[Rebirth] Décalage ignoré : {} illisible ou vaisseau non calé dans la sauvegarde.", OFFSET); return; }
        Shift s = new Shift(hull.box(o[0], o[1], o[2]), Integer.parseInt(w[0]), Integer.parseInt(w[1]), Integer.parseInt(w[2]));
        for (String k : new String[]{"data", "blocks", "entities", "players"}) if (t.contains(k)) t.put(k, s.tag(t.get(k), k));
        LOG.info("[Rebirth] Sauvegarde décalée de {} : {} position(s) déplacée(s).", String.join(" ", w), s.moved);
    }

    /** Prépare l'import : copie le fichier dans a-appliquer ; il sera appliqué au prochain démarrage. */
    static String stage(MinecraftServer srv, String folder, String file) throws IOException {
        Path src = root(srv).resolve(folder).resolve(file);
        if (!Files.isRegularFile(src)) return null;
        Path dst = root(srv).resolve(PENDING);
        Files.createDirectories(dst);
        Files.copy(src, dst.resolve(file), StandardCopyOption.REPLACE_EXISTING);
        return srv.getServerDirectory().relativize(dst.resolve(file)).toString();
    }

    /** Avant le chargement du monde : applique ce qui attend dans a-appliquer. */
    public static void onAboutToStart(ServerAboutToStartEvent ev) {
        MinecraftServer srv = ev.getServer();
        Path pend = root(srv).resolve(PENDING);
        for (String f : new String[]{"config.dat", "joueurs.dat"}) {
            Path p = pend.resolve(f);
            if (!Files.isRegularFile(p)) continue;
            try {
                CompoundTag t = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap());
                shift(t, pend);
                int data = writeData(srv, t.getCompound("data"));
                int pl = 0;
                if (t.contains("players")) {
                    Path pd = srv.getWorldPath(LevelResource.PLAYER_DATA_DIR);
                    Files.createDirectories(pd);
                    CompoundTag ps = t.getCompound("players");
                    for (String uuid : ps.getAllKeys()) { NbtIo.writeCompressed(ps.getCompound(uuid).getCompound("nbt"), pd.resolve(uuid + ".dat")); pl++; }
                }
                if (t.contains("blocks")) {
                    Files.createDirectories(pend);
                    CompoundTag b = new CompoundTag();
                    ListTag all = t.getList("blocks", Tag.TAG_COMPOUND).copy();
                    all.addAll(t.getList("entities", Tag.TAG_COMPOUND));
                    b.put("blocks", all);
                    NbtIo.writeCompressed(b, pend.resolve(BLOCKS));
                }
                Path done = root(srv).resolve("appliques");
                Files.createDirectories(done);
                Files.move(p, done.resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH'h'mm_")) + f), StandardCopyOption.REPLACE_EXISTING);
                LOG.info("[Rebirth] Import de {} : {} fichier(s) de données, {} joueur(s).", f, data, pl);
            } catch (IOException e) {
                LOG.error("[Rebirth] Import de {} impossible", f, e);
            }
        }
        try { Files.deleteIfExists(pend.resolve(OFFSET)); } catch (IOException ignored) {}
        loadPendingBlocks(srv);
    }

    private static int writeData(MinecraftServer srv, CompoundTag dims) throws IOException {
        int n = 0;
        for (String dim : dims.getAllKeys()) {
            ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dim));
            Path dir = dataDir(srv, key);
            Files.createDirectories(dir);
            CompoundTag d = dims.getCompound(dim);
            for (String name : d.getAllKeys()) { NbtIo.writeCompressed(d.getCompound(name), dir.resolve(name + ".dat")); n++; }
        }
        return n;
    }

    /* ------------------------------------------------ réglages des blocs, appliqués au chargement */

    private static final String BLOCKS = "blocs-en-attente.dat";
    private static final List<CompoundTag> PENDING_BLOCKS = new ArrayList<>();
    private static int applied, skipped;

    private static void loadPendingBlocks(MinecraftServer srv) {
        PENDING_BLOCKS.clear();
        Path p = root(srv).resolve(PENDING).resolve(BLOCKS);
        if (!Files.isRegularFile(p)) return;
        try {
            ListTag l = NbtIo.readCompressed(p, NbtAccounter.unlimitedHeap()).getList("blocks", Tag.TAG_COMPOUND);
            for (Tag t : l) PENDING_BLOCKS.add((CompoundTag) t);
            LOG.info("[Rebirth] {} réglage(s) de blocs en attente.", PENDING_BLOCKS.size());
        } catch (IOException e) { LOG.error("[Rebirth] Lecture des réglages de blocs impossible", e); }
    }

    private static void savePendingBlocks(MinecraftServer srv) {
        Path p = root(srv).resolve(PENDING).resolve(BLOCKS);
        try {
            if (PENDING_BLOCKS.isEmpty()) { Files.deleteIfExists(p); return; }
            ListTag l = new ListTag();
            l.addAll(PENDING_BLOCKS);
            CompoundTag t = new CompoundTag();
            t.put("blocks", l);
            Files.createDirectories(p.getParent());
            NbtIo.writeCompressed(t, p);
        } catch (IOException e) { LOG.error("[Rebirth] Écriture des réglages de blocs impossible", e); }
    }

    /** Toutes les 2 s : applique les réglages des blocs dont le tronçon est chargé. */
    public static void onTick(ServerTickEvent.Post ev) {
        MinecraftServer srv = ev.getServer();
        if (PENDING_BLOCKS.isEmpty() || srv.getTickCount() % 40 != 0) return;
        int before = PENDING_BLOCKS.size();
        Iterator<CompoundTag> it = PENDING_BLOCKS.iterator();
        int budget = 400;
        while (it.hasNext() && budget > 0) {
            CompoundTag e = it.next();
            ServerLevel l = srv.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(e.getString("dim"))));
            if (l == null) continue;
            BlockPos pos = BlockPos.of(e.getLong("pos"));
            if (!l.isLoaded(pos)) continue;
            budget--;
            it.remove();
            if (e.contains("entity")) {
                CompoundTag n = e.getCompound("nbt");
                if (n.hasUUID("UUID") && l.getEntity(n.getUUID("UUID")) != null) { skipped++; continue; }
                net.minecraft.world.entity.Entity en = net.minecraft.world.entity.EntityType.loadEntityRecursive(n, l, x -> x);
                if (en != null && l.addFreshEntity(en)) applied++; else skipped++;
                continue;
            }
            String block = BuiltInRegistries.BLOCK.getKey(l.getBlockState(pos).getBlock()).toString();
            BlockEntity be = l.getBlockEntity(pos);
            if (be == null || !block.equals(e.getString("block"))) { skipped++; continue; }
            try {
                be.loadWithComponents(e.getCompound("nbt"), l.registryAccess());
                be.setChanged();
                l.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
                applied++;
            } catch (RuntimeException ex) { skipped++; LOG.warn("[Rebirth] Réglage du bloc {} non appliqué : {}", pos, ex.toString()); }
        }
        if (PENDING_BLOCKS.size() != before) {
            savePendingBlocks(srv);
            if (PENDING_BLOCKS.isEmpty()) LOG.info("[Rebirth] Réglages des blocs appliqués : {} ; ignorés (bloc absent ou différent) : {}.", applied, skipped);
        }
    }

    public static void onStopping(ServerStoppingEvent ev) { if (!PENDING_BLOCKS.isEmpty()) savePendingBlocks(ev.getServer()); }

    /* ================================================================ commandes */

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rebirth").requires(s -> s.hasPermission(3))
                .then(Commands.literal("sauvegarde")
                        .executes(c -> { help(c.getSource()); return 1; })
                        .then(Commands.literal("exporter")
                                .executes(c -> doExport(c.getSource(), true, true))
                                .then(Commands.literal("config").executes(c -> doExport(c.getSource(), true, false)))
                                .then(Commands.literal("joueurs").executes(c -> doExport(c.getSource(), false, true))))
                        .then(Commands.literal("importer")
                                .then(Commands.literal("config").then(folderArg().executes(c -> doImport(c.getSource(), StringArgumentType.getString(c, "dossier"), "config.dat"))))
                                .then(Commands.literal("joueurs").then(folderArg().executes(c -> doImport(c.getSource(), StringArgumentType.getString(c, "dossier"), "joueurs.dat"))))
                                .then(Commands.literal("tout").then(folderArg().executes(c -> doImport(c.getSource(), StringArgumentType.getString(c, "dossier"), "config.dat")
                                        + doImport(c.getSource(), StringArgumentType.getString(c, "dossier"), "joueurs.dat")))))
                        .then(Commands.literal("annuler").executes(c -> {
                            Path p = root(c.getSource().getServer()).resolve(PENDING);
                            try { for (String f : new String[]{"config.dat", "joueurs.dat", OFFSET}) Files.deleteIfExists(p.resolve(f)); }
                            catch (IOException e) { c.getSource().sendFailure(Component.literal("Annulation impossible : " + e.getMessage())); return 0; }
                            c.getSource().sendSuccess(() -> Component.literal("Import annulé : rien ne sera appliqué au prochain démarrage."), true);
                            return 1;
                        }))));
    }

    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, String> folderArg() {
        return Commands.argument("dossier", StringArgumentType.string()).suggests((c, b) -> SharedSuggestionProvider.suggest(folders(c.getSource().getServer()), b));
    }

    private static List<String> folders(MinecraftServer srv) {
        List<String> out = new ArrayList<>();
        Path r = root(srv);
        if (Files.isDirectory(r)) try (Stream<Path> s = Files.list(r)) {
            s.filter(Files::isDirectory).map(p -> p.getFileName().toString()).filter(n -> !n.equals(PENDING) && !n.equals("appliques")).sorted(Comparator.reverseOrder()).forEach(out::add);
        } catch (IOException ignored) {}
        return out;
    }

    private static void help(CommandSourceStack s) {
        s.sendSuccess(() -> Component.literal("""
                Sauvegarde Rebirth (hors du dossier du monde, dans rebirth-sauvegardes/) :
                /rebirth sauvegarde exporter [config|joueurs] : écrit config.dat et/ou joueurs.dat
                /rebirth sauvegarde importer config|joueurs|tout <dossier> : appliqué au prochain démarrage
                /rebirth sauvegarde annuler : annule un import préparé
                Monde neuf : posez config.dat et joueurs.dat dans rebirth-sauvegardes/a-appliquer/ avant de démarrer.
                Vaisseau recollé ailleurs : faites d'abord /rebirth vaisseau caler, puis importez ; le décalage est calculé tout seul.
                (ou écrivez « dx dy dz » dans a-appliquer/decalage.txt)"""), false);
    }

    private static int doExport(CommandSourceStack s, boolean config, boolean players) {
        try {
            String sum = export(s.getServer(), config, players);
            s.sendSuccess(() -> Component.literal("Sauvegarde Rebirth exportée.\n" + sum), true);
            return 1;
        } catch (IOException e) {
            s.sendFailure(Component.literal("Export impossible : " + e.getMessage()));
            return 0;
        }
    }

    private static int doImport(CommandSourceStack s, String folder, String file) {
        try {
            String at = stage(s.getServer(), folder, file);
            if (at == null) { s.sendFailure(Component.literal("Pas de " + file + " dans rebirth-sauvegardes/" + folder + ".")); return 0; }
            String off = autoOffset(s.getServer(), folder);
            if (off != null) s.sendSuccess(() -> Component.literal("Le vaisseau n'est plus au même endroit : toutes ses positions seront décalées de " + off + " (rebirth-sauvegardes/a-appliquer/" + OFFSET + ")."), true);
            s.sendSuccess(() -> Component.literal(file + " prêt (" + at + "). Redémarrez le serveur : il sera appliqué avant le chargement du monde, puis rangé dans rebirth-sauvegardes/appliques."), true);
            return 1;
        } catch (IOException e) {
            s.sendFailure(Component.literal("Import impossible : " + e.getMessage()));
            return 0;
        }
    }
}

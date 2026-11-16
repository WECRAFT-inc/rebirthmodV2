package fr.wecraft.rebirth.build;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.command.RebirthCommand;
import it.unimi.dsi.fastutil.ints.Int2CharMap;
import it.unimi.dsi.fastutil.ints.Int2CharOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Lissage d'un build voxelisé (modèle 3D importé) : retire les pics et les débris flottants, comble les creux d'un bloc.
 *
 *   /rebirth lisser pos1 | pos2 [pos]        sélection (par défaut : le bloc visé)
 *   /rebirth lisser apercu [doux|normal|fort] [debris]   calcule et montre en particules (rouge = retiré, vert = ajouté)
 *   /rebirth lisser appliquer                applique le dernier aperçu (ou calcule puis applique)
 *   /rebirth lisser annuler                  rétablit les blocs de la dernière application
 *   /rebirth lisser stop                     interrompt le travail en cours
 *
 * Règles (voisins = les 6 faces) :
 *   - un bloc plein avec 0 ou 1 voisin plein est un pic ou une poussière : retiré ; répété sur plusieurs passes,
 *     les pics de plusieurs blocs s'érodent depuis leur pointe ;
 *   - une case d'air entourée de 5 faces pleines (4 en mode fort) est un creux ou un trou : comblée avec le bloc
 *     le plus présent autour ;
 *   - un groupe de blocs isolé (aucun contact avec le reste) plus petit que le seuil « debris » est retiré.
 * Jamais touchés : blocs à entité (portes du mod, consoles, coffres…), blocs non pleins (escaliers, dalles, vitres…),
 * liquides, et tout ce qui est hors de la sélection.
 */
public final class BuildSmoother {
    private BuildSmoother() {}

    enum Mode {
        DOUX(1, 5, 0), NORMAL(3, 5, 8), FORT(6, 4, 32);
        final int passes, fillMin, debris;
        Mode(int passes, int fillMin, int debris) { this.passes = passes; this.fillMin = fillMin; this.debris = debris; }
    }

    /** Volume maximal d'une sélection (cases). Le vaisseau entier (≈ 800 × 240 × 96) passe. */
    private static final long MAX_VOLUME = 32_000_000L;
    private static final int READ_BUDGET = 600_000;
    private static final int WRITE_BUDGET = 6_000;
    private static final int PREVIEW_TICKS = 20 * 45;
    private static final int PREVIEW_RADIUS = 56;
    private static final int PREVIEW_MAX = 2_500;
    private static final int SET_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.2f), 1.6f);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.2f, 1f, 0.45f), 1.6f);

    /** Travail en cours (un seul à la fois sur le serveur). */
    private static Job job;
    /** Dernier plan calculé, par joueur. */
    private static final Map<UUID, Plan> PLANS = new HashMap<>();
    /** Dernière application, par joueur. */
    private static final Map<UUID, Plan> UNDO = new HashMap<>();
    private static final UUID CONSOLE = new UUID(0, 0);

    /* =============================================================== commandes */

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rebirth").requires(s -> s.hasPermission(2)).then(command()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("lisser")
                .then(Commands.literal("pos1").executes(c -> pos(c, 0, null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(c -> pos(c, 0, BlockPosArgument.getBlockPos(c, "pos")))))
                .then(Commands.literal("pos2").executes(c -> pos(c, 1, null))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos()).executes(c -> pos(c, 1, BlockPosArgument.getBlockPos(c, "pos")))))
                .then(Commands.literal("apercu").executes(c -> start(c, Mode.NORMAL, -1, false))
                        .then(Commands.argument("force", StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[]{"doux", "normal", "fort"}, b))
                                .executes(c -> start(c, mode(c), -1, false))
                                .then(Commands.argument("debris", IntegerArgumentType.integer(0, 4096))
                                        .executes(c -> start(c, mode(c), IntegerArgumentType.getInteger(c, "debris"), false)))))
                .then(Commands.literal("appliquer").executes(BuildSmoother::cmdApply))
                .then(Commands.literal("annuler").executes(BuildSmoother::cmdUndo))
                .then(Commands.literal("stop").executes(c -> {
                    if (job == null) return say(c, "Aucun travail en cours.", true);
                    job = null;
                    return say(c, "Travail interrompu. Les blocs déjà posés restent ; « annuler » ne couvre que les applications terminées.", false);
                }));
    }

    private static Mode mode(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        String s = StringArgumentType.getString(c, "force").toLowerCase(Locale.ROOT);
        for (Mode m : Mode.values()) if (m.name().toLowerCase(Locale.ROOT).equals(s)) return m;
        throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(Component.literal("Force inconnue : doux, normal ou fort.")).create();
    }

    private static UUID key(CommandSourceStack s) { return s.getEntity() != null ? s.getEntity().getUUID() : CONSOLE; }

    private static int pos(CommandContext<CommandSourceStack> c, int idx, BlockPos given) {
        BlockPos p = given;
        if (p == null) {
            p = BlockPos.containing(c.getSource().getPosition());
            if (c.getSource().getEntity() instanceof ServerPlayer pl) {
                HitResult hit = pl.pick(160, 0, false);
                if (hit.getType() == HitResult.Type.BLOCK) p = ((BlockHitResult) hit).getBlockPos();
            }
        }
        RebirthCommand.setSelection(c.getSource(), idx, p);
        BlockPos[] sel = RebirthCommand.selection(c.getSource());
        String size = "";
        if (sel != null && sel[0] != null && sel[1] != null) {
            long v = (long) (Math.abs(sel[0].getX() - sel[1].getX()) + 1) * (Math.abs(sel[0].getY() - sel[1].getY()) + 1) * (Math.abs(sel[0].getZ() - sel[1].getZ()) + 1);
            size = String.format(Locale.ROOT, " · sélection de %,d blocs", v);
        }
        return say(c, "Position " + (idx + 1) + " : " + p.toShortString() + size + ".", false);
    }

    private static int start(CommandContext<CommandSourceStack> c, Mode mode, int debris, boolean applyAfter) {
        if (job != null) return say(c, "Un lissage est déjà en cours (" + job.stage() + "). /rebirth lisser stop pour l'interrompre.", true);
        BlockPos[] sel = RebirthCommand.selection(c.getSource());
        if (sel == null || sel[0] == null || sel[1] == null)
            return say(c, "Définissez d'abord la zone : /rebirth lisser pos1 puis /rebirth lisser pos2 (bloc visé ou coordonnées).", true);
        ServerLevel level = c.getSource().getLevel();
        BlockPos min = new BlockPos(Math.min(sel[0].getX(), sel[1].getX()), Math.max(level.getMinBuildHeight(), Math.min(sel[0].getY(), sel[1].getY())), Math.min(sel[0].getZ(), sel[1].getZ()));
        BlockPos max = new BlockPos(Math.max(sel[0].getX(), sel[1].getX()), Math.min(level.getMaxBuildHeight() - 1, Math.max(sel[0].getY(), sel[1].getY())), Math.max(sel[0].getZ(), sel[1].getZ()));
        long vol = (long) (max.getX() - min.getX() + 3) * (max.getY() - min.getY() + 3) * (max.getZ() - min.getZ() + 3);
        if (vol > MAX_VOLUME) return say(c, String.format(Locale.ROOT, "Zone trop grande (%,d blocs, maximum %,d). Découpez-la en plusieurs morceaux.", vol, MAX_VOLUME), true);
        job = new Job(level, min, max, mode, debris < 0 ? mode.debris : debris, key(c.getSource()), c.getSource(), applyAfter);
        return say(c, String.format(Locale.ROOT, "Analyse de %,d blocs (force %s, débris < %d)…", vol, mode.name().toLowerCase(Locale.ROOT), job.debris), false);
    }

    private static int cmdApply(CommandContext<CommandSourceStack> c) {
        if (job != null) return say(c, "Un lissage est déjà en cours (" + job.stage() + ").", true);
        Plan p = PLANS.get(key(c.getSource()));
        if (p == null) return start(c, Mode.NORMAL, -1, true);
        PLANS.remove(key(c.getSource()));
        job = Job.applying(p, key(c.getSource()), c.getSource(), false);
        return say(c, String.format(Locale.ROOT, "Application : %,d blocs retirés, %,d ajoutés…", p.removed, p.added), false);
    }

    private static int cmdUndo(CommandContext<CommandSourceStack> c) {
        if (job != null) return say(c, "Un lissage est en cours (" + job.stage() + ").", true);
        Plan p = UNDO.remove(key(c.getSource()));
        if (p == null) return say(c, "Rien à annuler.", true);
        job = Job.applying(p.reversed(), key(c.getSource()), c.getSource(), true);
        return say(c, String.format(Locale.ROOT, "Annulation de %,d modifications…", p.size()), false);
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg, boolean error) {
        Component m = Component.literal("[LISSAGE] " + msg).withStyle(error ? ChatFormatting.RED : ChatFormatting.GOLD);
        if (error) c.getSource().sendFailure(m); else c.getSource().sendSuccess(() -> m, false);
        return error ? 0 : 1;
    }

    private static void tell(CommandSourceStack src, Component msg) {
        try { src.sendSystemMessage(msg); } catch (Exception ignored) {}
    }

    /* ======================================================= API pour d'autres outils */

    static boolean busy() { return job != null; }

    /** Propose un plan déjà calculé : aperçu en particules, puis application par « appliquerCmd ». */
    static void offer(CommandSourceStack src, UUID owner, Plan p, String title, String applyCmd, String undoCmd) {
        p.previewUntil = p.level.getServer().getTickCount() + PREVIEW_TICKS;
        PLANS.put(owner, p);
        tell(src, Component.literal(String.format(Locale.ROOT, "[%s] %,d blocs retirés, %,d posés ou remplacés.", title, p.removed, p.added)).withStyle(ChatFormatting.GOLD)
                .append(Component.literal("\nRouge = retiré, vert = posé (visible 45 s autour de vous). ").withStyle(ChatFormatting.GRAY))
                .append(Job.button("[appliquer]", applyCmd, ChatFormatting.GREEN)).append(Component.literal(" "))
                .append(Job.button("[annuler la dernière application]", undoCmd, ChatFormatting.YELLOW)));
    }

    /** Applique le plan en attente du joueur. Renvoie un message d'erreur, ou null si l'application démarre. */
    static String applyPending(CommandSourceStack src, UUID owner) {
        if (job != null) return "Un travail est déjà en cours (" + job.stage() + ").";
        Plan p = PLANS.remove(owner);
        if (p == null) return "Aucun plan en attente.";
        job = Job.applying(p, owner, src, false);
        tell(src, Component.literal(String.format(Locale.ROOT, "[LISSAGE] Application : %,d modifications…", p.size())).withStyle(ChatFormatting.GOLD));
        return null;
    }

    static String undoLast(CommandSourceStack src, UUID owner) {
        if (job != null) return "Un travail est déjà en cours (" + job.stage() + ").";
        Plan p = UNDO.remove(owner);
        if (p == null) return "Rien à annuler.";
        job = Job.applying(p.reversed(), owner, src, true);
        tell(src, Component.literal(String.format(Locale.ROOT, "[LISSAGE] Annulation de %,d modifications…", p.size())).withStyle(ChatFormatting.GOLD));
        return null;
    }

    static UUID ownerOf(CommandSourceStack s) { return key(s); }

    /* ================================================================== boucle */

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post e) {
        if (job != null) {
            try {
                job.step();
            } catch (Exception ex) {
                RebirthMod.LOGGER.error("Lissage interrompu", ex);
                tell(job.src, Component.literal("[LISSAGE] Erreur : " + ex.getMessage()).withStyle(ChatFormatting.RED));
                job = null;
            }
        }
        if (e.getServer().getTickCount() % 10 == 0) showPreviews(e.getServer());
    }

    private static void showPreviews(net.minecraft.server.MinecraftServer server) {
        if (PLANS.isEmpty()) return;
        long now = server.getTickCount();
        for (Map.Entry<UUID, Plan> en : PLANS.entrySet()) {
            Plan p = en.getValue();
            if (now > p.previewUntil) continue;
            ServerPlayer pl = server.getPlayerList().getPlayer(en.getKey());
            if (pl == null || pl.serverLevel() != p.level) continue;
            double px = pl.getX(), py = pl.getY(), pz = pl.getZ(), r2 = (double) PREVIEW_RADIUS * PREVIEW_RADIUS;
            int shown = 0;
            for (int i = 0; i < p.size() && shown < PREVIEW_MAX; i++) {
                long l = p.pos[i];
                double x = BlockPos.getX(l) + 0.5, y = BlockPos.getY(l) + 0.5, z = BlockPos.getZ(l) + 0.5;
                if ((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz) > r2) continue;
                p.level.sendParticles(pl, p.after[i].isAir() ? RED : GREEN, true, x, y, z, 1, 0, 0, 0, 0);
                shown++;
            }
        }
    }

    /* =================================================================== plan */

    /** Liste de modifications : position, état avant, état après. */
    static final class Plan {
        final ServerLevel level;
        final long[] pos;
        final BlockState[] before, after;
        int removed, added, debrisRemoved;
        long previewUntil;

        Plan(ServerLevel level, long[] pos, BlockState[] before, BlockState[] after) {
            this.level = level; this.pos = pos; this.before = before; this.after = after;
            for (BlockState s : after) if (s.isAir()) removed++; else added++;
        }
        int size() { return pos.length; }
        Plan reversed() { return new Plan(level, pos, after, before); }
    }

    /* ==================================================================== job */

    private static final class Job {
        enum Stage { READ, COMPUTE, WRITE }

        final ServerLevel level;
        final UUID owner;
        final CommandSourceStack src;
        final boolean applyAfter, undoing;
        Mode mode;
        int debris;
        Stage stage;

        // Lecture : grille couvrant la sélection + 1 bloc de marge (voisins des bords).
        BlockPos min, max;
        int x0, y0, z0, sx, sy, sz;
        char[] grid;
        final List<BlockState> palette = new ArrayList<>();
        final Map<BlockState, Character> index = new IdentityHashMap<>();
        boolean[] solid, editable;
        int cx, cz, cx1, cz1, secY, secY1;
        CompletableFuture<Plan> compute;

        // Écriture
        Plan plan;
        int wi;
        final IntArrayList done = new IntArrayList();

        Job(ServerLevel level, BlockPos min, BlockPos max, Mode mode, int debris, UUID owner, CommandSourceStack src, boolean applyAfter) {
            this.level = level; this.min = min; this.max = max; this.mode = mode; this.debris = debris;
            this.owner = owner; this.src = src; this.applyAfter = applyAfter; this.undoing = false;
            x0 = min.getX() - 1; y0 = min.getY() - 1; z0 = min.getZ() - 1;
            sx = max.getX() - min.getX() + 3; sy = max.getY() - min.getY() + 3; sz = max.getZ() - min.getZ() + 3;
            grid = new char[sx * sy * sz];
            palette.add(Blocks.AIR.defaultBlockState());
            cx = cx0(); cz = (z0) >> 4; cx1 = (x0 + sx - 1) >> 4; cz1 = (z0 + sz - 1) >> 4;
            secY = Math.max(level.getMinSection(), y0 >> 4); secY1 = Math.min(level.getMaxSection() - 1, (y0 + sy - 1) >> 4);
            stage = Stage.READ;
        }
        private int cx0() { return x0 >> 4; }

        private Job(Plan p, UUID owner, CommandSourceStack src, boolean undoing) {
            this.level = p.level; this.owner = owner; this.src = src; this.applyAfter = false; this.undoing = undoing;
            this.plan = p; this.stage = Stage.WRITE;
        }
        static Job applying(Plan p, UUID owner, CommandSourceStack src, boolean undoing) { return new Job(p, owner, src, undoing); }

        String stage() {
            return switch (stage) {
                case READ -> String.format(Locale.ROOT, "lecture %d %%", (int) (100.0 * ((cx - cx0()) * (cz1 - (z0 >> 4) + 1) + (cz - (z0 >> 4))) / Math.max(1, (cx1 - cx0() + 1) * (cz1 - (z0 >> 4) + 1))));
                case COMPUTE -> "calcul";
                case WRITE -> String.format(Locale.ROOT, "%s %d %%", undoing ? "annulation" : "application", 100 * wi / Math.max(1, plan.size()));
            };
        }

        void step() {
            switch (stage) {
                case READ -> read();
                case COMPUTE -> {
                    if (!compute.isDone()) return;
                    Plan p = compute.join();
                    grid = null;
                    if (p.size() == 0) {
                        tell(src, Component.literal("[LISSAGE] Rien à changer avec ces réglages.").withStyle(ChatFormatting.GOLD));
                        job = null;
                        return;
                    }
                    if (applyAfter) { plan = p; stage = Stage.WRITE; tell(src, msg(p, "Application")); return; }
                    p.previewUntil = level.getServer().getTickCount() + PREVIEW_TICKS;
                    PLANS.put(owner, p);
                    tell(src, msg(p, "Aperçu").append(Component.literal("\nRouge = retiré, vert = ajouté (visible 45 s autour de vous). ").withStyle(ChatFormatting.GRAY))
                            .append(button("[appliquer]", "/rebirth lisser appliquer", ChatFormatting.GREEN)).append(Component.literal(" "))
                            .append(button("[plus doux]", "/rebirth lisser apercu doux", ChatFormatting.YELLOW)).append(Component.literal(" "))
                            .append(button("[plus fort]", "/rebirth lisser apercu fort", ChatFormatting.RED)));
                    job = null;
                }
                case WRITE -> write();
            }
        }

        private MutableComponent msg(Plan p, String what) {
            return Component.literal(String.format(Locale.ROOT, "[LISSAGE] %s : %,d blocs retirés (dont %,d en débris flottants), %,d creux comblés.",
                    what, p.removed, p.debrisRemoved, p.added)).withStyle(ChatFormatting.GOLD);
        }

        static MutableComponent button(String label, String cmd, ChatFormatting color) {
            return Component.literal(label).withStyle(s -> s.withColor(color).withUnderlined(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(cmd))));
        }

        /* ---------------- lecture, section 16³ par section, sur plusieurs ticks */
        private void read() {
            int budget = READ_BUDGET;
            while (budget > 0) {
                if (cx > cx1) { startCompute(); return; }
                LevelChunk chunk = level.getChunk(cx, cz);
                for (int sY = secY; sY <= secY1; sY++) {
                    LevelChunkSection sec = chunk.getSection(chunk.getSectionIndexFromSectionY(sY));
                    if (sec == null || sec.hasOnlyAir()) { budget -= 16; continue; }
                    int bx0 = Math.max(x0, cx << 4), bx1 = Math.min(x0 + sx - 1, (cx << 4) + 15);
                    int bz0 = Math.max(z0, cz << 4), bz1 = Math.min(z0 + sz - 1, (cz << 4) + 15);
                    int by0 = Math.max(y0, sY << 4), by1 = Math.min(y0 + sy - 1, (sY << 4) + 15);
                    BlockState last = null;
                    char lastId = 0;
                    for (int y = by0; y <= by1; y++)
                        for (int z = bz0; z <= bz1; z++)
                            for (int x = bx0; x <= bx1; x++) {
                                BlockState st = sec.getBlockState(x & 15, y & 15, z & 15);
                                char id;
                                if (st == last) id = lastId;
                                else { id = st.isAir() ? 0 : idOf(st); last = st; lastId = id; }
                                grid[idx(x - x0, y - y0, z - z0)] = id;
                            }
                    budget -= (bx1 - bx0 + 1) * (by1 - by0 + 1) * (bz1 - bz0 + 1);
                }
                if (++cz > cz1) { cz = z0 >> 4; cx++; }
            }
        }

        private char idOf(BlockState st) {
            Character c = index.get(st);
            if (c != null) return c;
            if (palette.size() >= Character.MAX_VALUE) throw new IllegalStateException("trop de types de blocs différents dans la zone");
            char id = (char) palette.size();
            palette.add(st);
            index.put(st, id);
            return id;
        }

        int idx(int x, int y, int z) { return (y * sz + z) * sx + x; }

        private void startCompute() {
            int n = palette.size();
            solid = new boolean[n];
            editable = new boolean[n];
            for (int i = 1; i < n; i++) {
                BlockState st = palette.get(i);
                boolean full;
                try { full = st.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); } catch (Exception ex) { full = false; }
                boolean liquid = !st.getFluidState().isEmpty() && !full;
                solid[i] = !liquid;
                editable[i] = !liquid && full && !st.hasBlockEntity();
            }
            stage = Stage.COMPUTE;
            compute = CompletableFuture.supplyAsync(this::computePlan);
        }

        /* ---------------- calcul (hors du thread serveur : uniquement des tableaux) */
        private Plan computePlan() {
            final char[] g = grid;
            final Int2CharOpenHashMap orig = new Int2CharOpenHashMap();
            orig.defaultReturnValue(Character.MAX_VALUE);
            final int dX = 1, dY = sx * sz, dZ = sx;
            final int[] dirs = {dX, -dX, dY, -dY, dZ, -dZ};
            int debrisCount = 0;

            // 1. Débris flottants : groupes (6-connexes) entièrement dans la sélection, sans contact avec les bords.
            if (debris > 0) {
                BitSet seen = new BitSet(g.length);
                IntArrayList queue = new IntArrayList(), comp = new IntArrayList();
                for (int y = 1; y < sy - 1; y++)
                    for (int z = 1; z < sz - 1; z++)
                        for (int x = 1; x < sx - 1; x++) {
                            int i = idx(x, y, z);
                            if (!solid[g[i]] || seen.get(i)) continue;
                            queue.clear(); comp.clear();
                            queue.add(i); seen.set(i);
                            boolean touchesEdge = false, protectedBlock = false, tooBig = false;
                            for (int q = 0; q < queue.size(); q++) {
                                int c = queue.getInt(q);
                                if (!tooBig) comp.add(c);
                                if (!editable[g[c]]) protectedBlock = true;
                                int cx = c % sx, cz = (c / sx) % sz, cy = c / dY;
                                if (cx <= 1 || cy <= 1 || cz <= 1 || cx >= sx - 2 || cy >= sy - 2 || cz >= sz - 2) touchesEdge = true;
                                if (comp.size() > debris) tooBig = true;
                                if (cx == 0 || cy == 0 || cz == 0 || cx == sx - 1 || cy == sy - 1 || cz == sz - 1) continue;   // marge : pas d'expansion
                                for (int d : dirs) {
                                    int nb = c + d;
                                    if (nb < 0 || nb >= g.length || seen.get(nb) || !solid[g[nb]]) continue;
                                    seen.set(nb); queue.add(nb);
                                }
                            }
                            if (touchesEdge || tooBig || protectedBlock) continue;
                            for (int k = 0; k < comp.size(); k++) {
                                int c = comp.getInt(k);
                                if (orig.get(c) == Character.MAX_VALUE) orig.put(c, g[c]);
                                g[c] = 0;
                                debrisCount++;
                            }
                        }
            }

            // 2. Passes de lissage, chaque passe calculée sur l'état de la précédente.
            IntArrayList chIdx = new IntArrayList();
            List<Character> chVal = new ArrayList<>();
            int[] count = new int[palette.size()];
            for (int pass = 0; pass < mode.passes; pass++) {
                chIdx.clear(); chVal.clear();
                for (int y = 1; y < sy - 1; y++)
                    for (int z = 1; z < sz - 1; z++)
                        for (int x = 1; x < sx - 1; x++) {
                            int i = idx(x, y, z);
                            char cur = g[i];
                            int n = 0;
                            for (int d : dirs) if (solid[g[i + d]]) n++;
                            if (cur != 0) {
                                if (editable[cur] && n <= 1) { chIdx.add(i); chVal.add((char) 0); }
                            } else if (n >= mode.fillMin) {
                                char best = 0; int bestN = 0;
                                for (int d : dirs) { char nb = g[i + d]; if (editable[nb] && ++count[nb] > bestN) { bestN = count[nb]; best = nb; } }
                                for (int d : dirs) count[g[i + d]] = 0;
                                if (best != 0) { chIdx.add(i); chVal.add(best); }
                            }
                        }
                if (chIdx.isEmpty()) break;
                for (int k = 0; k < chIdx.size(); k++) {
                    int i = chIdx.getInt(k);
                    if (orig.get(i) == Character.MAX_VALUE) orig.put(i, g[i]);
                    g[i] = chVal.get(k);
                }
            }

            // 3. Différence avec l'état d'origine.
            IntArrayList keyList = new IntArrayList();
            for (Int2CharMap.Entry en : orig.int2CharEntrySet()) if (en.getCharValue() != g[en.getIntKey()]) keyList.add(en.getIntKey());
            int[] keys = keyList.toIntArray();
            Arrays.sort(keys);
            long[] pos = new long[keys.length];
            BlockState[] before = new BlockState[keys.length], after = new BlockState[keys.length];
            for (int k = 0; k < keys.length; k++) {
                int i = keys[k];
                int x = i % sx, z = (i / sx) % sz, y = i / dY;
                pos[k] = BlockPos.asLong(x0 + x, y0 + y, z0 + z);
                before[k] = palette.get(orig.get(i));
                after[k] = palette.get(g[i]);
            }
            Plan p = new Plan(level, pos, before, after);
            p.debrisRemoved = debrisCount;
            return p;
        }

        /* ---------------- écriture, sur plusieurs ticks */
        private void write() {
            BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
            int end = Math.min(plan.size(), wi + WRITE_BUDGET);
            for (; wi < end; wi++) {
                mp.set(plan.pos[wi]);
                BlockState cur = level.getBlockState(mp);
                if (plan.before[wi] == null) {                                // plan externe : état avant relevé maintenant
                    if (cur == plan.after[wi] || cur.hasBlockEntity()) continue;
                    plan.before[wi] = cur;
                } else if (cur != plan.before[wi]) continue;                   // le monde a changé depuis l'aperçu
                level.setBlock(mp, plan.after[wi], SET_FLAGS);
                done.add(wi);
            }
            if (wi < plan.size()) return;
            int[] ok = done.toIntArray();
            long[] pos = new long[ok.length];
            BlockState[] b = new BlockState[ok.length], a = new BlockState[ok.length];
            for (int k = 0; k < ok.length; k++) { pos[k] = plan.pos[ok[k]]; b[k] = plan.before[ok[k]]; a[k] = plan.after[ok[k]]; }
            Plan applied = new Plan(level, pos, b, a);
            int skipped = plan.size() - ok.length;
            if (!undoing) UNDO.put(owner, applied);
            tell(src, Component.literal(String.format(Locale.ROOT, "[LISSAGE] %s : %,d blocs modifiés%s.%s",
                    undoing ? "Annulation terminée" : "Terminé", ok.length,
                    skipped > 0 ? String.format(Locale.ROOT, " (%,d ignorés : modifiés entre-temps)", skipped) : "",
                    undoing ? "" : " /rebirth lisser annuler pour revenir en arrière. Pensez à /rebirth rescan pour les compartiments."))
                    .withStyle(ChatFormatting.GOLD));
            job = null;
        }
    }
}

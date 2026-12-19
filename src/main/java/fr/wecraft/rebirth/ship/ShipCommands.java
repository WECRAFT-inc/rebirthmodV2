package fr.wecraft.rebirth.ship;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import fr.wecraft.rebirth.atmosphere.Compartment;
import fr.wecraft.rebirth.atmosphere.CompartmentManager;
import fr.wecraft.rebirth.chip.ChipData;
import fr.wecraft.rebirth.meridian.ShipSnapshot;
import fr.wecraft.rebirth.nav.Navigation;
import fr.wecraft.rebirth.nav.ShipMotion;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Commandes d'organisation pour se déplacer dans le Meridian et caler sa forme :
 * /rebirth tp passerelle | point <nom> | piece <nom>, /rebirth point definir|supprimer|liste,
 * /rebirth vaisseau caler [origine] | oublier | abord.
 */
public final class ShipCommands {

    /** Points nommés du vaisseau (comme des « home » partagés). */
    public static final class Points extends SavedData {
        final Map<String, CompoundTag> map = new LinkedHashMap<>();

        static Points get(MinecraftServer srv) {
            return srv.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Points::new, Points::load, null), "rebirth_ship_points");
        }

        static Points load(CompoundTag t, HolderLookup.Provider r) {
            Points p = new Points();
            for (String k : t.getAllKeys()) p.map.put(k, t.getCompound(k));
            return p;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
            map.forEach(t::put);
            return t;
        }
    }

    private static final SuggestionProvider<CommandSourceStack> POINTS = (c, b) ->
            SharedSuggestionProvider.suggest(Points.get(c.getSource().getServer()).map.keySet(), b);
    private static final SuggestionProvider<CommandSourceStack> ROOMS = (c, b) -> SharedSuggestionProvider.suggest(roomNames().stream().map(ShipCommands::quote).toList(), b);

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("rebirth").requires(s -> s.hasPermission(2))
                .then(Commands.literal("tp")
                        .then(Commands.literal("passerelle").executes(ShipCommands::toBridge))
                        .then(Commands.literal("point").then(Commands.argument("nom", StringArgumentType.word()).suggests(POINTS).executes(c -> toPoint(c, StringArgumentType.getString(c, "nom")))))
                        .then(Commands.literal("piece").then(Commands.argument("nom", StringArgumentType.string()).suggests(ROOMS).executes(ShipCommands::toRoom))))
                .then(Commands.literal("point")
                        .then(Commands.literal("definir").then(Commands.argument("nom", StringArgumentType.word()).executes(ShipCommands::setPoint)))
                        .then(Commands.literal("supprimer").then(Commands.argument("nom", StringArgumentType.word()).suggests(POINTS).executes(ShipCommands::delPoint)))
                        .then(Commands.literal("liste").executes(ShipCommands::listPoints)))
                .then(Commands.literal("vaisseau")
                        .then(Commands.literal("caler").executes(c -> calibrate(c, null))
                                .then(Commands.argument("origine", BlockPosArgument.blockPos()).executes(c -> calibrate(c, BlockPosArgument.getBlockPos(c, "origine")))))
                        .then(Commands.literal("fixer").then(Commands.argument("origine", BlockPosArgument.blockPos()).executes(ShipCommands::fix)))
                        .then(Commands.literal("oublier").executes(ShipCommands::forget))
                        .then(Commands.literal("abord").executes(ShipCommands::status))));
    }

    // ------------------------------------------------------------------ points

    private static int setPoint(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String n = StringArgumentType.getString(c, "nom").toLowerCase(Locale.ROOT);
        CompoundTag t = new CompoundTag();
        t.putString("dim", p.level().dimension().location().toString());
        t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
        t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
        Points pts = Points.get(c.getSource().getServer());
        pts.map.put(n, t); pts.setDirty();
        return ok(c, "Point « " + n + " » enregistré ici." + (n.equals("passerelle") ? " /rebirth tp passerelle y mène." : " /rebirth tp point " + n + " y mène."));
    }

    private static int delPoint(CommandContext<CommandSourceStack> c) {
        String n = StringArgumentType.getString(c, "nom").toLowerCase(Locale.ROOT);
        Points pts = Points.get(c.getSource().getServer());
        if (pts.map.remove(n) == null) return fail(c, "Aucun point « " + n + " ».");
        pts.setDirty();
        return ok(c, "Point « " + n + " » supprimé.");
    }

    private static int listPoints(CommandContext<CommandSourceStack> c) {
        Set<String> k = Points.get(c.getSource().getServer()).map.keySet();
        return ok(c, k.isEmpty() ? "Aucun point. /rebirth point definir <nom> à l'endroit voulu." : "Points : " + String.join(", ", k));
    }

    private static int toPoint(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        CompoundTag t = Points.get(c.getSource().getServer()).map.get(name.toLowerCase(Locale.ROOT));
        if (t == null) return fail(c, "Aucun point « " + name + " ». Créez-le sur place : /rebirth point definir " + name.toLowerCase(Locale.ROOT));
        ServerLevel lvl = c.getSource().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("dim"))));
        if (lvl == null) return fail(c, "La dimension de ce point n'existe plus.");
        p.teleportTo(lvl, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
        return ok(c, "Téléporté : " + name + ".");
    }

    private static int toBridge(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        if (Points.get(c.getSource().getServer()).map.containsKey("passerelle")) return toPoint(c, "passerelle");
        // Sinon : la pièce qui s'appelle « passerelle » dans la console
        for (String n : roomNames()) if (norm(n).contains("passerelle")) return toRoom(c, n);
        return fail(c, "Passerelle inconnue : placez-vous dessus et faites /rebirth point definir passerelle.");
    }

    // ------------------------------------------------------------------ pièces

    private static List<String> roomNames() {
        List<String> out = new ArrayList<>();
        try {
            for (JsonElement e : ChipData.arr(ChipData.get(), "rooms")) {
                JsonObject r = e.getAsJsonObject();
                out.add(ChipData.str(r, "n", ChipData.str(r, "id", "?")));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static String roomId(String name) {
        String want = norm(name);
        for (JsonElement e : ChipData.arr(ChipData.get(), "rooms")) {
            JsonObject r = e.getAsJsonObject();
            if (norm(ChipData.str(r, "n", "")).equals(want) || norm(ChipData.str(r, "id", "")).equals(want)) return ChipData.str(r, "id", "");
        }
        for (JsonElement e : ChipData.arr(ChipData.get(), "rooms")) {
            JsonObject r = e.getAsJsonObject();
            if (norm(ChipData.str(r, "n", "")).contains(want)) return ChipData.str(r, "id", "");
        }
        return name;
    }

    private static int toRoom(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        return toRoom(c, StringArgumentType.getString(c, "nom"));
    }

    private static int toRoom(CommandContext<CommandSourceStack> c, String name) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        String id = roomId(name);
        for (ServerLevel level : c.getSource().getServer().getAllLevels()) {
            for (Compartment comp : CompartmentManager.get(level).all()) {
                if (!ShipSnapshot.roomId(level, comp).equals(id)) continue;
                BlockPos spot = standable(level, comp);
                if (spot == null) return fail(c, "Pas d'endroit où se tenir dans « " + name + " ».");
                p.teleportTo(level, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, p.getYRot(), p.getXRot());
                return ok(c, "Téléporté : " + name + ".");
            }
        }
        return fail(c, "Pièce « " + name + " » introuvable (nom donné dans la console).");
    }

    /** Case libre (2 de haut) sur un sol, la plus proche du centre de la pièce. */
    private static BlockPos standable(ServerLevel level, Compartment comp) {
        long sx = 0, sy = 0, sz = 0; int n = 0;
        for (long l : comp.cells()) { sx += BlockPos.getX(l); sy += BlockPos.getY(l); sz += BlockPos.getZ(l); n++; }
        if (n == 0) return null;
        double cx = (double) sx / n, cy = (double) sy / n, cz = (double) sz / n;
        BlockPos best = null; double bd = Double.MAX_VALUE;
        for (long l : comp.cells()) {
            BlockPos q = BlockPos.of(l);
            if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty() || !level.getBlockState(q.above()).getCollisionShape(level, q.above()).isEmpty()) continue;
            if (level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty()) continue;
            double d = q.distToCenterSqr(cx, cy, cz);
            if (d < bd) { bd = d; best = q; }
        }
        return best;
    }

    // ------------------------------------------------------------------ forme du vaisseau

    private static int calibrate(CommandContext<CommandSourceStack> c, BlockPos guess) {
        MinecraftServer srv = c.getSource().getServer();
        if (ShipHull.meridian() == null) return fail(c, "Forme du Meridian absente du mod.");
        float s = ShipPlacement.calibrate(srv, guess);
        if (s < 0) return fail(c, "Trop peu du vaisseau est chargé ici pour le reconnaître. Approchez-vous de la coque (ou donnez l'origine approximative du schematic).");
        if (s < 0.6f) return fail(c, String.format(Locale.ROOT, "Vaisseau pas reconnu (meilleure correspondance %.0f %%). Donnez l'origine approximative : /rebirth vaisseau caler <x y z>, ou fixez-la : /rebirth vaisseau fixer <x y z>.", s * 100));
        ShipPlacement pl = ShipPlacement.get(srv);
        ShipMotion.sync(srv, null);
        return ok(c, String.format(Locale.ROOT, "Meridian reconnu : origine du schematic en %d %d %d (%.0f %% de la coque retrouvée). Le « à bord » suit maintenant sa forme.", pl.x, pl.y, pl.z, s * 100));
    }

    private static int fix(CommandContext<CommandSourceStack> c) {
        BlockPos o = BlockPosArgument.getBlockPos(c, "origine");
        ShipPlacement.get(c.getSource().getServer()).place(o.getX(), o.getY(), o.getZ(), 1f);
        ShipMotion.sync(c.getSource().getServer(), null);
        return ok(c, "Origine du schematic fixée en " + o.toShortString() + ".");
    }

    private static int forget(CommandContext<CommandSourceStack> c) {
        ShipPlacement.get(c.getSource().getServer()).clear();
        ShipMotion.sync(c.getSource().getServer(), null);
        return ok(c, "Calage oublié : retour à la zone des pièces.");
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        MinecraftServer srv = c.getSource().getServer();
        ShipPlacement pl = ShipPlacement.get(srv);
        boolean on = ShipMotion.aboard(srv, p.serverLevel(), p.position());
        String how = pl.set ? String.format(Locale.ROOT, "forme du schematic (origine %d %d %d, %.0f %%)", pl.x, pl.y, pl.z, pl.score * 100) : "zone des pièces (vaisseau pas encore calé : /rebirth vaisseau caler)";
        return ok(c, (on ? "Vous êtes à bord." : "Vous n'êtes pas à bord.") + " Détection : " + how + ".");
    }

    /** Calage automatique de temps en temps tant qu'il n'est pas fait. */
    public static void autoCalibrate(MinecraftServer srv) {
        if (ShipPlacement.get(srv).set || ShipHull.meridian() == null) return;
        if (ShipPlacement.calibrate(srv, null) >= 0.6f) ShipMotion.sync(srv, null);
    }

    // ------------------------------------------------------------------ outils

    private static String norm(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }

    private static String quote(String s) { return s.matches("[A-Za-z0-9_.+-]+") ? s : "\"" + s.replace("\"", "") + "\""; }

    private static int ok(CommandContext<CommandSourceStack> c, String m) {
        c.getSource().sendSuccess(() -> Component.literal(m).withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> c, String m) {
        c.getSource().sendFailure(Component.literal(m));
        return 0;
    }

    private ShipCommands() {}
}

package fr.wecraft.rebirth.salle;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.giant.GiantCoreBlock;
import fr.wecraft.rebirth.giant.GiantSpec;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Plan d'une salle préfabriquée, écrit par tools/salles/salles.py. Repère : x vers la droite en entrant, y vers le haut (0 = là où l'on
 * marche), p = profondeur depuis la paroi d'entrée. Les états sont donnés pour une salle où l'on entre en regardant vers le nord.
 */
public final class Salle {
    /** Un bloc du plan ; coque : fait partie des murs, du plancher ou du plafond. */
    public record Bloc(int x, int y, int p, BlockState etat, boolean coque) {}
    /** Une machine : bas du milieu de sa façade, direction de la façade, et machine que son interrupteur commande (rang, ou -1). */
    public record Machine(int x, int y, int p, GiantCoreBlock bloc, Direction facade, int lien) {}
    /** Où et dans quel sens poser : la case du sol au milieu de l'entrée, et la direction dans laquelle on entre. */
    public record Lieu(BlockPos o, Direction dir) {
        public BlockPos at(int x, int y, int p) { Direction r = dir.getClockWise(); return new BlockPos(o.getX() + r.getStepX() * x + dir.getStepX() * p, o.getY() + y, o.getZ() + r.getStepZ() * x + dir.getStepZ() * p); }
        public Rotation tour() { return switch (dir) { case EAST -> Rotation.CLOCKWISE_90; case SOUTH -> Rotation.CLOCKWISE_180; case WEST -> Rotation.COUNTERCLOCKWISE_90; default -> Rotation.NONE; }; }
    }

    public final String id, nom, texte;
    public final int largeur, profondeur, bas, haut;
    public final List<Bloc> blocs = new ArrayList<>();
    public final List<Machine> machines = new ArrayList<>();

    private static Map<String, Salle> toutes;
    public static final List<String> IDS = List.of("atlas", "reacteur", "saut", "vie");
    public static synchronized Map<String, Salle> toutes() {
        if (toutes == null) {
            Map<String, Salle> m = new LinkedHashMap<>();
            for (String id : IDS) try (var in = Salle.class.getResourceAsStream("/data/rebirth/salles/" + id + ".json")) {
                m.put(id, new Salle(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()));
            } catch (Exception e) { RebirthMod.LOGGER.error("Plan de salle illisible : {}", id, e); }
            toutes = m;
        }
        return toutes;
    }
    public static Salle de(String id) { return toutes().get(id); }

    private Salle(JsonObject j) throws Exception {
        id = j.get("id").getAsString(); nom = j.get("nom").getAsString(); texte = j.get("texte").getAsString();
        largeur = j.get("largeur").getAsInt(); profondeur = j.get("profondeur").getAsInt(); bas = j.get("bas").getAsInt(); haut = j.get("haut").getAsInt();
        List<BlockState> pal = new ArrayList<>();
        for (var s : j.getAsJsonArray("palette")) pal.add(BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s.getAsString(), false).blockState());
        for (var e : j.getAsJsonArray("blocs")) { JsonArray a = e.getAsJsonArray(); for (int i = 0; i < a.get(3).getAsInt(); i++) blocs.add(new Bloc(a.get(2).getAsInt() + i, a.get(0).getAsInt(), a.get(1).getAsInt(), pal.get(a.get(4).getAsInt()), a.get(5).getAsInt() == 1)); }
        for (var e : j.getAsJsonArray("machines")) {
            JsonArray a = e.getAsJsonArray();
            if (BuiltInRegistries.BLOCK.get(RebirthMod.id(a.get(3).getAsString())) instanceof GiantCoreBlock b) machines.add(new Machine(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), b, Direction.byName(a.get(4).getAsString()), a.get(5).getAsInt()));
            else throw new IllegalStateException("machine inconnue : " + a.get(3));
        }
    }

    public int hauteur() { return haut - bas + 1; }
    /** Boîte du monde occupée par la salle, murs compris. */
    public AABB boite(Lieu l) { int r = largeur / 2; return AABB.encapsulatingFullBlocks(l.at(-r, bas, 0), l.at(r, haut, profondeur - 1)); }
    public Direction facade(Lieu l, Machine m) { return l.tour().rotate(m.facade); }
    /** Cases d'une machine (le cœur en premier). */
    public List<BlockPos> cases(Lieu l, Machine m) {
        GiantSpec s = m.bloc.spec; BlockPos c = l.at(m.x, m.y, m.p); Direction f = facade(l, m); List<BlockPos> r = new ArrayList<>(); r.add(c);
        for (int x = s.minX(); x <= s.maxX(); x++) for (int y = 0; y < s.h(); y++) for (int z = 0; z < s.d(); z++) if (x != 0 || y != 0 || z != 0) r.add(GiantCoreBlock.local(c, f, x, y, -z));
        return r;
    }
    public AABB boite(Lieu l, Machine m) { List<BlockPos> c = cases(l, m); AABB b = new AABB(c.get(0)); for (BlockPos p : c) b = b.minmax(new AABB(p)); return b; }
}

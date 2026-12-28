package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.atmosphere.ShipStores;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.door.Doors;
import fr.wecraft.rebirth.door.PressureDoorBlockEntity;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Courant, air, eau, combustible, pannes et plombs : la règle « ça tourne ou pas », d'un bout à l'autre. */
final class SystemesSelfTest {
    private SystemesSelfTest() {}

    private static GiantCoreBlockEntity poser(ServerLevel l, BlockPos p, Block b) {
        l.setBlock(p, b.defaultBlockState(), 2);
        GiantCoreBlockEntity m = (GiantCoreBlockEntity) l.getBlockEntity(p); m.onLoad(); PowerGrid.get(l.getServer()).register(l, p); return m;
    }
    private static void tours(ServerLevel l, int n, GiantCoreBlockEntity... ms) { for (int i = 0; i < n; i++) { for (GiantCoreBlockEntity m : ms) m.tick(); if (i % 10 == 9) PowerGrid.get(l.getServer()).calculer(l.getServer()); } }

    /** Renvoie ce qui cloche, ou null. */
    static String run(ServerLevel l, BlockPos p) {
        MinecraftServer s = l.getServer(); ShipStores st = ShipStores.get(s); PowerGrid g = PowerGrid.get(s); Damage d = Damage.get(s);
        double o2 = st.o2, n2 = st.n2, fuel = st.combustible, etat = st.reacteur;
        GiantCoreBlockEntity fus = poser(l, p, ModBlocks.FUSION_REACTOR.get()), ele = poser(l, p.east(14), ModBlocks.INDUSTRIAL_ELECTROLYZER.get()), rec = poser(l, p.east(20), ModBlocks.ATMO_RECYCLER.get()), eau = poser(l, p.east(26), ModBlocks.WATER_TANK.get());
        GiantCoreBlockEntity[] t = {fus, ele, rec, eau};
        PressureDoorBlockEntity porte = Doors.placeForTest(l, p.offset(0, 12, 0), 1, 2, Direction.SOUTH, Direction.EAST, Direction.UP);
        try {
            st.combustible = 0; tours(l, 120, t);
            if (!g.mode().equals("secours")) return "sans combustible, mode " + g.mode();
            if (g.powered(l, ele.getBlockPos())) return "électrolyseur alimenté sans réacteur";
            st.combustible = 1; tours(l, 120, t);
            if (!g.mode().equals("normal") || !g.powered(l, ele.getBlockPos())) return "réacteur plein, mode " + g.mode();
            st.avancer(s, 1); if (st.air()) return "de l'air sans eau";
            var trem = ((Machines.WaterTank) eau).itemPort(0, 3, 0, Direction.UP); ItemStack reste = trem.insertItem(0, new ItemStack(Items.BLUE_ICE, 64), false);
            if (!reste.isEmpty() || st.water(s) != ShipStores.CUVE_MB) return "glace : " + st.water(s) + " mB, reste " + reste;
            if (trem.insertItem(0, new ItemStack(Items.ICE, 3), false).getCount() != 3) return "cuve pleine qui accepte encore";
            st.o2 = ShipStores.capO2() / 2; st.avancer(s, 60);
            if (!st.air() || st.partO2() <= 0.5) return "air non produit : " + st.cause(s) + ", réserve " + st.partO2();
            if (st.water(s) >= ShipStores.CUVE_MB) return "l'eau ne baisse pas";
            // panne : le recycleur s'arrête, la réserve baisse ; réparé, elle remonte
            d.panne(l, rec.getBlockPos(), "auto-test"); tours(l, 20, t); double a = st.partO2(); st.avancer(s, 60);
            if (st.air() || st.partO2() >= a) return "recycleur en panne sans effet";
            d.forget(l, rec.getBlockPos()); tours(l, 20, t); st.avancer(s, 2); if (!st.air()) return "recycleur réparé, pas d'air : " + st.cause(s);
            // trappes
            st.reacteur = 1; st.combustible = 0.4; String e = st.ouvrirTrappes(s, true); if (e != null) return "trappes : " + e;
            double c = st.combustible; for (int i = 0; i < 30; i++) st.avancer(s, 1); boolean monte = st.combustible > c; st.ouvrirTrappes(s, false); if (!monte) return "trappes ouvertes, le combustible ne monte pas"; if (st.reacteur >= 1) return "trappes ouvertes, le réacteur ne s'use pas";
            d.forget(l, fus.getBlockPos()); g.rearmer(s, null); tours(l, 20, t);
            if (PowerGrid.auReacteur(s) == null) return "réacteur à bord introuvable pour le réarmement";
            // plombs : la porte s'ouvre, puis se referme au réarmement
            if (porte == null || porte.isOpen()) return "porte de l'essai absente ou ouverte";
            g.sauter(s, "auto-test"); boolean vide = fr.wecraft.rebirth.atmosphere.CompartmentManager.isVacuumDimension(l);
            if (!vide && !porte.isOpen()) return "plombs sautés, porte fermée"; if (vide && porte.isOpen()) return "porte ouverte sur le vide";
            if (g.powered(l, ele.getBlockPos()) && calc(g, s, l, ele)) return "plombs sautés, machine alimentée";
            g.rearmer(s, "auto-test"); if (porte.isOpen()) return "plombs réarmés, porte ouverte";
            return null;
        } finally {
            for (GiantCoreBlockEntity m : t) { d.forget(l, m.getBlockPos()); l.setBlock(m.getBlockPos(), Blocks.AIR.defaultBlockState(), 2); }
            for (int v = 0; v < 2; v++) l.setBlock(p.offset(0, 12 + v, 0), Blocks.AIR.defaultBlockState(), 2);
            g.rearmer(s, null); st.o2 = o2; st.n2 = n2; st.combustible = fuel; st.reacteur = etat; g.calculer(s);
        }
    }
    private static boolean calc(PowerGrid g, MinecraftServer s, ServerLevel l, GiantCoreBlockEntity m) { g.calculer(s); return g.powered(l, m.getBlockPos()); }
}

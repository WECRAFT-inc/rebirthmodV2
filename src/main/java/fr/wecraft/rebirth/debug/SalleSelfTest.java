package fr.wecraft.rebirth.debug;

import fr.wecraft.rebirth.RebirthMod;
import fr.wecraft.rebirth.giant.Accessoires;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.GiantPartBlockEntity;
import fr.wecraft.rebirth.power.PowerGrid;
import fr.wecraft.rebirth.salle.Chantiers;
import fr.wecraft.rebirth.salle.EscalierPasserelle;
import fr.wecraft.rebirth.salle.Passerelle;
import fr.wecraft.rebirth.salle.Salle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Salles préfabriquées : montage dans les quatre sens, emprise complète, interrupteurs qui coupent la bonne machine, démontage qui rend tout. */
final class SalleSelfTest {
    private final ServerLevel l; private int t; private Chantiers.Pose a, b, coeur; private String err;
    SalleSelfTest(ServerLevel l) { this.l = l; }

    boolean tick() {
        try {
            switch (t++) {
                case 0 -> { int k = 0; for (Salle s : Salle.toutes().values()) for (Direction d : Direction.Plane.HORIZONTAL) { if (Salle.IDS.indexOf(s.id) > 3 && d != Direction.EAST && (d != Direction.NORTH || !s.serie.equals("base"))) continue; if (err == null) err = aller(s, d, new BlockPos(2100 + 70 * k++, 140, 2100)); } if (Salle.toutes().size() != Salle.IDS.size()) err = "plans lus : " + Salle.toutes().keySet(); }
                case 1 -> { a = poser("vie", Direction.EAST, new BlockPos(24, 200, 24)); b = poser("reacteur", Direction.SOUTH, new BlockPos(-24, 200, -40)); }
                case 90 -> { if (err == null) err = liens(a, 4); if (err == null) err = liens(b, 2); }
                case 130 -> { if (err == null) err = coupes(b); }
                case 131 -> { Chantiers.de(l).demonter(l, a); Chantiers.de(l).demonter(l, b); if (err == null && !Chantiers.de(l).poses().isEmpty()) err = "salles restées au registre"; }
                case 132 -> { if (err == null) err = colonie(); if (err == null) err = serrure(); coeur = Chantiers.de(l).eclore(l, Salle.de(fr.wecraft.rebirth.monde.CoeurItem.SALLE), new Salle.Lieu(new BlockPos(24, 200, 24), Direction.NORTH), "essai", new java.util.UUID(1, 1)); if (err == null && !(l.getBlockEntity(coeurAt()) instanceof fr.wecraft.rebirth.monde.Colonie)) err = "le cœur n'est pas posé d'abord"; }
                default -> { if (t > 900 || t > 133 && coeur != null && coeur.fini()) {
                    if (err == null) err = coeur.fini() ? eclosion() : "éclosion inachevée : " + coeur.pourcent() + " %"; Chantiers.de(l).demonter(l, coeur); if (err == null) RebirthMod.LOGGER.info("REBIRTH_SELFTEST_OK salles"); else RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL salles {}", err); return true; } }
            }
        } catch (Throwable e) { RebirthMod.LOGGER.error("REBIRTH_SELFTEST_FAIL salles", e); return true; }
        return false;
    }
    private BlockPos coeurAt() { Salle.Machine m = coeur.salle.machines.get(0); return coeur.lieu.at(m.x(), m.y(), m.p()); }
    /** Pièce centrale montée depuis son cœur : chaque bloc du plan est là, le cœur n'a pas bougé. */
    private String eclosion() {
        if (!(l.getBlockEntity(coeurAt()) instanceof fr.wecraft.rebirth.monde.Colonie)) return "éclosion : cœur perdu";
        for (Salle.Bloc x : coeur.salle.blocs) if (!l.getBlockState(coeur.lieu.at(x.x(), x.y(), x.p())).is(x.etat().getBlock())) return "éclosion : il manque " + x.etat() + " en " + x.x() + " " + x.y() + " " + x.p();
        return null;
    }
    /** Coûts lisibles pour chaque module, décret unique par monde. */
    private String colonie() {
        var c = fr.wecraft.rebirth.monde.Couts.tous(); for (String id : Salle.IDS) { if (id.equals(fr.wecraft.rebirth.monde.CoeurItem.SALLE)) continue; if (!c.containsKey(id) || c.get(id).isEmpty() || c.get(id).containsKey(Items.AIR)) return "coût du module " + id; }
        if (l.getServer().getRecipeManager().byKey(RebirthMod.id("coeur_colonie")).isPresent()) return "le cœur se fabrique encore";
        String e = fr.wecraft.rebirth.monde.CoeurItem.decreter(l.getServer(), "mars", "A et B", "personne"); if (e != null) return "décret refusé : " + e;
        if (fr.wecraft.rebirth.monde.CoeurItem.decreter(l.getServer(), "mars", "A et B", "personne") == null) return "décret accepté deux fois"; if (!fr.wecraft.rebirth.nav.Navigation.coeurs().containsKey("mars")) return "aucun cœur à remettre";
        fr.wecraft.rebirth.nav.Navigation.revoquer("mars"); return fr.wecraft.rebirth.nav.Navigation.decrets().containsKey("mars") ? "décret non révoqué" : null;
    }
    /** Un pavé cassé puis reposé sur sa porte reprend son code et son propriétaire. */
    private String serrure() {
        BlockPos p = new BlockPos(0, 220, 0), q = p.offset(3, 1, 0); for (int x = -2; x <= 5; x++) for (int y = -1; y <= 4; y++) l.setBlock(p.offset(x, y, 0), Blocks.AIR.defaultBlockState(), 2);
        fr.wecraft.rebirth.door.Doors.placeForTest(l, p, 3, 3, Direction.SOUTH, Direction.EAST, Direction.UP); var etat = fr.wecraft.rebirth.registry.ModBlocks.KEYPAD.get().defaultBlockState(); java.util.UUID moi = new java.util.UUID(7, 7);
        l.setBlock(q, etat, 3); if (!(l.getBlockEntity(q) instanceof fr.wecraft.rebirth.security.SecurityReaderBlockEntity r) || r.bind(l) == null) return "pavé sans porte"; r.lock().owner = moi; r.lock().code = "4821"; r.lock().bio.put(moi, "Essai"); r.changed();
        l.setBlock(q, Blocks.AIR.defaultBlockState(), 3); l.setBlock(q, etat, 3); if (!(l.getBlockEntity(q) instanceof fr.wecraft.rebirth.security.SecurityReaderBlockEntity n) || n.bind(l) == null) return "pavé reposé sans porte";
        String e = !n.lock().code.equals("4821") || !moi.equals(n.lock().owner) || !n.lock().bio.containsKey(moi) ? "réglages de la porte perdus avec son pavé" : null;
        l.setBlock(q, Blocks.AIR.defaultBlockState(), 3); for (int x = 0; x < 3; x++) for (int y = 0; y < 3; y++) l.setBlock(p.offset(x, y, 0), Blocks.AIR.defaultBlockState(), 3); return e;
    }
    private Chantiers.Pose poser(String id, Direction d, BlockPos o) { Chantiers c = Chantiers.de(l); Chantiers.Pose q = c.commencer(l, Salle.de(id), new Salle.Lieu(o, d), false, "essai", new java.util.UUID(1, 1)); c.finir(l, q); return q; }

    private String aller(Salle s, Direction d, BlockPos o) {
        Salle.Lieu g = new Salle.Lieu(o, d); String n = s.id + "/" + d; Chantiers c = Chantiers.de(l);
        BlockPos coffre = g.at(2, 1, s.profondeur / 2), mur = g.at(1, 0, 0); l.setBlock(coffre, Blocks.CHEST.defaultBlockState(), 2); if (l.getBlockEntity(coffre) instanceof ChestBlockEntity k) k.setItem(3, new ItemStack(Items.DIAMOND, 5)); l.setBlock(mur, Blocks.SMOOTH_QUARTZ.defaultBlockState(), 2);
        if (!coffre.equals(Chantiers.gene(l, s, g, false, false))) return n + " : la gêne n'est pas vue (" + Chantiers.gene(l, s, g, false, false) + ")";
        if (Chantiers.gene(l, s, g, false, true) != null) return n + " : place refusée à l'organisateur";
        Chantiers.Pose q = c.commencer(l, s, g, false, "essai", new java.util.UUID(1, 1)); c.finir(l, q); if (!q.fini()) return n + " : montage inachevé";
        for (Salle.Bloc x : s.blocs) {
            BlockPos p = g.at(x.x(), x.y(), x.p()); BlockState e = x.etat().rotate(g.tour()), r = l.getBlockState(p);
            boolean ok = e.getBlock() instanceof Passerelle || e.getBlock() instanceof EscalierPasserelle || e.hasProperty(fr.wecraft.rebirth.chip.ShipLightBlock.AMBIANCE) ? r.is(e.getBlock()) : r == e;
            if (!ok) return n + " : " + r + " au lieu de " + e + " en " + x.x() + " " + x.y() + " " + x.p();
            if (e.getBlock() instanceof Passerelle && r != e) return n + " : garde-corps " + r + " au lieu de " + e + " en " + x.x() + " " + x.y() + " " + x.p();
        }
        for (Salle.Machine m : s.machines) for (BlockPos p : s.cases(g, m)) {
            var be = l.getBlockEntity(p); boolean coeur = p.equals(g.at(m.x(), m.y(), m.p()));
            boolean bon = coeur ? be instanceof GiantCoreBlockEntity w && w.facing() == s.facade(g, m) : be instanceof GiantPartBlockEntity z && g.at(m.x(), m.y(), m.p()).equals(z.core());
            if (!bon) return n + " : machine " + m.bloc().spec.id() + " incomplète en " + p.toShortString();
        }
        for (Salle.Porte e : s.portes) for (BlockPos p : s.cases(g, e)) if (!(l.getBlockEntity(p) instanceof fr.wecraft.rebirth.door.PressureDoorBlockEntity)) return n + " : porte absente en " + p.toShortString();
        if (s.portes.isEmpty()) for (int y = 0; y < 2; y++) for (int x = -1; x <= 1; x++) if (!l.getBlockState(g.at(x, y, 0)).isAir()) return n + " : entrée bouchée";
        c.demonter(l, q);
        if (!l.getBlockState(mur).is(Blocks.SMOOTH_QUARTZ)) return n + " : le mur d'avant n'est pas revenu";
        if (!(l.getBlockEntity(coffre) instanceof ChestBlockEntity k) || k.getItem(3).getCount() != 5) return n + " : le coffre d'avant n'est pas revenu";
        int reste = 0; int r = s.largeur / 2; for (int y = s.bas; y <= s.haut; y++) for (int p = 0; p < s.profondeur; p++) for (int x = -r; x <= r; x++) { BlockPos z = g.at(x, y, p); if (!z.equals(mur) && !z.equals(coffre) && !l.getBlockState(z).isAir()) reste++; }
        l.removeBlockEntity(coffre); l.setBlock(coffre, Blocks.AIR.defaultBlockState(), 2); l.setBlock(mur, Blocks.AIR.defaultBlockState(), 2);
        return reste > 0 ? n + " : " + reste + " blocs restent après démontage" : null;
    }
    /** Chaque interrupteur suit la machine prévue au plan. */
    private String liens(Chantiers.Pose q, int attendus) {
        int n = 0;
        for (Salle.Machine m : q.salle.machines) if (m.lien() >= 0) {
            Salle.Machine c = q.salle.machines.get(m.lien()); BlockPos p = q.lieu.at(m.x(), m.y(), m.p()), w = q.lieu.at(c.x(), c.y(), c.p());
            if (!(l.getBlockEntity(p) instanceof Accessoires.Interrupteur i)) return q.salle.id + " : pas d'interrupteur en " + p.toShortString();
            if (i.machine() == null || !i.machine().getBlockPos().equals(w)) return q.salle.id + " : interrupteur relié à " + (i.machine() == null ? "rien" : i.machine().powerLabel()) + " au lieu de " + c.bloc().spec.id();
            i.basculer(l, i.machine(), false, "l'essai"); if (PowerGrid.get(l.getServer()).isOn(l, w)) return q.salle.id + " : la machine n'est pas coupée";
            n++;
        }
        return n == attendus ? null : q.salle.id + " : " + n + " interrupteurs reliés sur " + attendus;
    }
    /** Coupure lue par les bobines, puis courant rendu par le réseau : l'interrupteur redescend de lui-même. */
    private String coupes(Chantiers.Pose q) {
        BlockPos c = q.lieu.at(q.salle.machines.get(0).x(), q.salle.machines.get(0).y(), q.salle.machines.get(0).p());
        for (Salle.Machine m : q.salle.machines) if (l.getBlockEntity(q.lieu.at(m.x(), m.y(), m.p())) instanceof Accessoires.Bobine b) { if (b.machine() == null) return "bobine sans machine"; if (b.running()) return "bobine en marche, machine coupée"; }
        PowerGrid.get(l.getServer()).setCut(PowerGrid.key(l, c), false);
        return PowerGrid.get(l.getServer()).isOn(l, c) ? null : "courant non rendu";
    }
}

package fr.wecraft.rebirth.atmosphere;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import fr.wecraft.rebirth.RebirthConfig;
import fr.wecraft.rebirth.blockentity.VentBlockEntity;
import fr.wecraft.rebirth.chem.Substance;
import fr.wecraft.rebirth.damage.Damage;
import fr.wecraft.rebirth.giant.GiantCoreBlockEntity;
import fr.wecraft.rebirth.giant.Machines;
import fr.wecraft.rebirth.power.PowerGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Réserves du vaisseau : combustible du réacteur, oxygène, azote des extincteurs, et l'eau des cuves.
 *
 * <pre>
 *   trappes extérieures ──► combustible ──► réacteur à fusion ──► courant dans tout le vaisseau
 *   cuve d'eau ──► électrolyseur (oxygène) + recycleur (CO₂) ──► air dans toutes les pièces qui ont une bouche
 * </pre>
 *
 * Rien ne se dose : une machine tourne ou ne tourne pas. Les réserves ne disent qu'une chose, combien de temps on tient. Elles ne
 * baissent que pendant le jeu (au moins un joueur en survie en ligne) et se figent sur demande entre deux séances.
 */
public final class ShipStores extends SavedData {
    private static final String NAME = "rebirth_ship_stores";
    public static final double ROOM_KPA = 101.3, ROOM_O2_KPA = 21.2, CO2_OK_KPA = 0.04;
    /** Contenance d'une cuve d'eau (mB). */
    public static final int CUVE_MB = 256_000;

    /** Oxygène et azote (mol) ; combustible du réacteur (0 à 1). */
    public double o2, n2, combustible = 1;
    /** État du réacteur, 1 neuf, 0 à bout : chaque plein par les trappes l'abîme. Trop bas, des feux partent dans le vaisseau. */
    public double reacteur = 1;
    private double entretien;
    private int nivReacteur;
    /** Trappes extérieures ouvertes : le combustible remonte. */
    private boolean trappes;
    /** Réserves figées par l'orga. */
    private boolean fige;
    /** Secondes de jeu écoulées. */
    private long joue;
    private double soif;
    private final Set<String> tanks = new HashSet<>();
    private final List<Compartment> ventilated = new ArrayList<>();
    public int roomsServed, roomsStarved;
    /** Derniers états, relevés chaque seconde. */
    private boolean oxygene, recycleur, air, temps;
    private int fuites, eau;
    private int nivCombustible, nivEau, nivAir;

    private static ShipStores cached;
    private static MinecraftServer cachedServer;

    public static ShipStores get(MinecraftServer server) {
        if (cached != null && cachedServer == server) return cached;
        cached = server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ShipStores::fresh, ShipStores::load), NAME);
        cachedServer = server;
        return cached;
    }

    private static ShipStores fresh() {
        ShipStores s = new ShipStores();
        s.o2 = capO2(); s.n2 = capN2();
        return s;
    }

    public static double capO2() { return Math.max(1, RebirthConfig.STORE_O2_CAP.get()); }
    public static double capN2() { return Math.max(1, RebirthConfig.STORE_N2_CAP.get()); }

    /* ------------------------------------------------------------------ état */

    /** L'air est produit : un électrolyseur (avec de l'eau) et un recycleur tournent. */
    public boolean air() { return air; }
    public boolean oxygene() { return oxygene; }
    public boolean recycleur() { return recycleur; }
    public boolean trappes() { return trappes; }
    public boolean fige() { return fige; }
    public int fuites() { return fuites; }
    /** Le temps de jeu court : quelqu'un joue et l'orga n'a pas figé les réserves. */
    public boolean temps() { return temps; }
    public long joue() { return joue; }
    public double partO2() { return Math.max(0, Math.min(1, o2 / capO2())); }
    public double partN2() { return Math.max(0, Math.min(1, n2 / capN2())); }
    public void figer(boolean f) { fige = f; setDirty(); }
    public void regler(String quoi, double part, MinecraftServer s) {
        part = Math.max(0, Math.min(1, part));
        switch (quoi) {
            case "combustible" -> combustible = part;
            case "oxygene" -> o2 = part * capO2();
            case "azote" -> n2 = part * capN2();
            case "reacteur" -> { reacteur = part; nivReacteur = usure(part); }
            case "eau" -> { int cap = waterCapacity(s), veut = (int) Math.round(cap * part), a = water(s); if (veut > a) fillWater(s, veut - a); else drainWater(s, a - veut); eau = water(s); }
            default -> {}
        }
        setDirty();
    }

    /** Une machine de ce genre tourne-t-elle à bord ? Alimentée et en état : cela suffit. */
    public static boolean marche(MinecraftServer s, Class<? extends GiantCoreBlockEntity> c) {
        for (GiantCoreBlockEntity m : GiantCoreBlockEntity.CHARGEES)
            if (c.isInstance(m) && !m.isRemoved() && m.getLevel() instanceof ServerLevel l && l.getServer() == s && aBordDe(l) && PowerGrid.get(s).powered(l, m.getBlockPos())) return true;
        return false;
    }
    /** Ce qui tourne sur une planète sert à la base, pas au vaisseau. */
    public static boolean aBordDe(ServerLevel l) { return fr.wecraft.rebirth.monde.Mondes.de(l) == null; }
    public static boolean aBord(MinecraftServer s, Class<? extends GiantCoreBlockEntity> c) {
        for (GiantCoreBlockEntity m : GiantCoreBlockEntity.CHARGEES) if (c.isInstance(m) && !m.isRemoved() && m.getLevel() instanceof ServerLevel l && l.getServer() == s && aBordDe(l)) return true;
        return false;
    }

    /* ------------------------------------------------------------------ état du réacteur */

    private static int usure(double e) { return e < 0.2 ? 3 : e < RebirthConfig.FEU_ETAT.get() ? 2 : e < 0.65 ? 1 : 0; }
    /** Use le réacteur d'une part de son état. */
    public void user(MinecraftServer s, double part) {
        reacteur = Math.max(0, reacteur - part); setDirty();
        int n = usure(reacteur);
        if (n > nivReacteur) alerte(s, String.format(Locale.ROOT, "Réacteur à fusion abîmé, état %.0f %%. %sEntretien : trousse à outils et pièces de rechange, accroupi sur le réacteur.", reacteur * 100, n >= 2 ? "Des départs de feu sont à craindre dans tout le vaisseau. " : ""), n >= 2);
        nivReacteur = n;
    }
    /** Une passe d'entretien sur le réacteur (cinq en tout, un lot de pièces à la première). Renvoie la ligne à afficher. */
    public String entretenir(ServerPlayer p) {
        if (reacteur > 0.995) return "Réacteur en parfait état.";
        if (entretien <= 0 && !Damage.takeParts(p, 1)) return "Il faut un lot de pièces de rechange pour l'entretien du réacteur.";
        entretien += 0.2;
        if (entretien < 0.99) return String.format(Locale.ROOT, "Entretien du réacteur : %.0f %%", entretien * 100);
        entretien = 0; reacteur = Math.min(1, reacteur + RebirthConfig.SOIN_REACTEUR.get()); nivReacteur = usure(reacteur); setDirty();
        return String.format(Locale.ROOT, "Réacteur entretenu : état %.0f %%.", reacteur * 100);
    }

    /* ------------------------------------------------------------------ gaz pris par les autres machines */

    /** Oxygène et azote se prennent en réserve ; hydrogène, CO₂ et méthane sont les restes de la production d'air, on n'en manque jamais. */
    public double take(Substance s, double mol) {
        if (mol <= 0) return 0;
        double a = s == Substance.O2 ? o2 : s == Substance.N2 ? n2 : mol, t = Math.min(mol, a);
        if (s == Substance.O2) o2 -= t; else if (s == Substance.N2) n2 -= t; else return t;
        setDirty(); return t;
    }
    public double put(Substance s, double mol) {
        if (mol <= 0) return 0;
        if (s == Substance.O2) { double t = Math.min(mol, Math.max(0, capO2() - o2)); o2 += t; setDirty(); return t; }
        if (s == Substance.N2) { double t = Math.min(mol, Math.max(0, capN2() - n2)); n2 += t; setDirty(); return t; }
        return mol;
    }

    /* ------------------------------------------------------------------ eau */

    public void addTank(ServerLevel l, BlockPos p) { if (tanks.add(PowerGrid.key(l, p))) setDirty(); }
    public void removeTank(ServerLevel l, BlockPos p) { if (tanks.remove(PowerGrid.key(l, p))) setDirty(); }

    private List<IFluidHandler> tankHandlers(MinecraftServer server) {
        List<IFluidHandler> out = new ArrayList<>();
        for (String k : new ArrayList<>(tanks)) {
            ServerLevel l = PowerGrid.levelAt(server, k);
            BlockPos p = PowerGrid.posAt(k);
            if (l == null || !l.isLoaded(p)) continue;
            if (l.getBlockEntity(p) instanceof Machines.WaterTank wt) out.add(wt.tank());
        }
        return out;
    }

    /** Eau disponible dans toutes les cuves (mB). */
    public int water(MinecraftServer server) { int n = 0; for (IFluidHandler h : tankHandlers(server)) n += h.getFluidInTank(0).getAmount(); return n; }
    public int waterCapacity(MinecraftServer server) { int n = 0; for (IFluidHandler h : tankHandlers(server)) n += h.getTankCapacity(0); return n; }
    /** Consommation du vaisseau (mB par seconde de jeu). */
    public static double soifParSeconde() { return CUVE_MB / (RebirthConfig.EAU_HEURES.get() * 3600); }

    /** Puise de l'eau dans les cuves, la plus pleine d'abord ; renvoie les mB obtenus. */
    public int drainWater(MinecraftServer server, int mB) {
        int left = mB;
        List<IFluidHandler> hs = tankHandlers(server);
        hs.sort((a, b) -> Integer.compare(b.getFluidInTank(0).getAmount(), a.getFluidInTank(0).getAmount()));
        for (IFluidHandler h : hs) { if (left <= 0) break; left -= h.drain(left, IFluidHandler.FluidAction.EXECUTE).getAmount(); }
        return mB - left;
    }
    public int fillWater(MinecraftServer server, int mB) {
        int left = mB;
        for (IFluidHandler h : tankHandlers(server)) { if (left <= 0) break; left -= h.fill(new FluidStack(net.minecraft.world.level.material.Fluids.WATER, left), IFluidHandler.FluidAction.EXECUTE); }
        return mB - left;
    }

    /* ------------------------------------------------------------------ trappes extérieures */

    /** Ouvre ou ferme les trappes de collecte du combustible. Renvoie une raison de refus, ou null. */
    public String ouvrirTrappes(MinecraftServer s, boolean ouvrir) {
        if (ouvrir == trappes) return null;
        if (ouvrir) {
            if (!aBord(s, Machines.Fusion.class)) return "Aucun réacteur à fusion à bord.";
            if (fr.wecraft.rebirth.space.Hyperspace.isActive()) return "Impossible pendant un saut : rien à récolter en hyperespace.";
            if (combustible > 0.995) return "Le combustible est déjà plein.";
        }
        trappes = ouvrir; setDirty();
        alerte(s, ouvrir ? String.format(Locale.ROOT, "Trappes extérieures ouvertes : le combustible remonte (%.0f %%). Risque pour le réacteur et les plombs tant qu'elles le restent.", combustible * 100)
                : String.format(Locale.ROOT, "Trappes extérieures fermées : combustible à %.0f %%.", combustible * 100), ouvrir);
        for (ServerPlayer p : equipage(s)) p.playNotifySound(ouvrir ? net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_OPEN : net.minecraft.sounds.SoundEvents.IRON_TRAPDOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, .6f, .45f);
        return null;
    }

    private void trappesTick(MinecraftServer s, RandomSource r) {
        if (fr.wecraft.rebirth.space.Hyperspace.isActive()) { ouvrirTrappes(s, false); return; }
        double n = RebirthConfig.TRAPPES_MINUTES.get() * 60;
        combustible = Math.min(1, combustible + 1 / n); user(s, RebirthConfig.USURE_PLEIN.get() / n);
        if (r.nextDouble() < parSeconde(RebirthConfig.TRAPPES_RISQUE_REACTEUR.get(), n) * (2 - reacteur)) Machines.Fusion.casser(s, "un débris est entré par les trappes extérieures");
        if (r.nextDouble() < parSeconde(RebirthConfig.TRAPPES_RISQUE_PLOMBS.get(), n)) PowerGrid.get(s).sauter(s, "surtension par les trappes extérieures");
        if (combustible >= 1) ouvrirTrappes(s, false);
    }
    /** Risque d'une seconde, pour un risque donné sur n secondes. */
    static double parSeconde(double total, double n) { return total >= 1 ? 1 / Math.max(1, n / 2) : 1 - Math.pow(1 - total, 1 / Math.max(1, n)); }

    /* ------------------------------------------------------------------ temps qui passe */

    private void seconde(MinecraftServer s) {
        RandomSource r = s.overworld().getRandom();
        temps = essai || !fige && !joueurs(s).isEmpty();
        boolean elec = marche(s, Machines.Electrolyzer.class); recycleur = marche(s, Machines.Recycler.class);
        eau = water(s); oxygene = elec && eau > 0; air = oxygene && recycleur;
        fuites = Damage.get(s).fuites(s);
        if (temps) {
            joue++;
            if (elec && eau > 0) { soif += soifParSeconde(); int n = (int) soif; if (n > 0) { soif -= n; drainWater(s, n); } }
            if (Machines.Fusion.enMarche(s)) { combustible = Math.max(0, combustible - 1 / (RebirthConfig.COMBUSTIBLE_HEURES.get() * 3600)); user(s, RebirthConfig.USURE_HEURE.get() / 3600); }
        }
        if (trappes) trappesTick(s, r);
        double cap = capO2();
        if (fuites > 0) { if (temps) o2 -= cap * fuites / (RebirthConfig.BRECHE_MINUTES.get() * 60); }
        else if (air) { o2 += cap / (RebirthConfig.AIR_RECHARGE_MINUTES.get() * 60); n2 += capN2() / (RebirthConfig.AIR_RECHARGE_MINUTES.get() * 60); }
        else if (temps) o2 -= cap / (RebirthConfig.AIR_RESERVE_MINUTES.get() * 60);
        o2 = Math.max(0, Math.min(cap, o2)); n2 = Math.max(0, Math.min(capN2(), n2));
        setDirty();
        pieces(s, elec);
        alertes(s, elec);
    }

    /** Chaque pièce ventilée reste à l'air normal tant que l'air est produit ou qu'il en reste en réserve ; sinon l'oxygène baisse partout. */
    private void pieces(MinecraftServer server, boolean elec) {
        ventilated.clear();
        boolean tient = o2 > 0 || air && fuites == 0;
        // seule l'eau manque : on suffoque, on n'en meurt pas
        double plancher = elec && recycleur && eau <= 0 && fuites == 0 ? RebirthConfig.AIR_PLANCHER_KPA.get() : 0;
        double normal = RebirthConfig.VENT_MOL_PER_SECOND.get(), fast = RebirthConfig.VENT_FAST_MOL_PER_SECOND.get();
        int served = 0, starved = 0;
        PowerGrid grid = PowerGrid.get(server);
        for (ServerLevel level : server.getAllLevels()) {
            CompartmentManager m = CompartmentManager.get(level);
            for (Compartment c : new ArrayList<>(m.all())) {
                if (c.status() != Compartment.Status.SEALED) continue;
                int nNormal = 0, nFill = 0, nDrain = 0;
                for (long v : c.vents()) {
                    BlockPos vp = BlockPos.of(v);
                    if (!level.isLoaded(vp) || !(level.getBlockEntity(vp) instanceof VentBlockEntity vb) || vb.isGrille() || !vb.isOpen()) continue;
                    if (grid.lightState(level, vp) == 0) continue;   // pièce dont on a coupé le courant : ventilateur arrêté
                    switch (vb.mode()) { case NORMAL -> nNormal++; case FILL -> nFill++; case DRAIN -> nDrain++; default -> {} }
                }
                double vol = Math.max(1, c.volume());
                var gas = c.gas();
                if (fr.wecraft.rebirth.fire.Incendies.noyer(server, level, c, vol)) { m.setDirty(); continue; }   // extinction à l'azote en cours
                if (nDrain > 0) {   // vidage d'une pièce ou d'un sas
                    double tot = gas.total(); if (tot > 1e-6) { gas.takeFraction(Math.min(1, nDrain * fast / tot)); m.setDirty(); }
                    continue;
                }
                if (nNormal + nFill == 0 || fr.wecraft.rebirth.airlock.AirlockCoreBlockEntity.auVide(level, c)) continue;
                ventilated.add(c); served++;
                if (!tient) {
                    if (c.o2KPa() < 16) starved++;
                    if (temps && c.o2KPa() > plancher) { gas.add(Substance.O2, -Math.min(gas.get(Substance.O2), Gas.moles(ROOM_O2_KPA / (RebirthConfig.AIR_CHUTE_MINUTES.get() * 60), vol))); m.setDirty(); }
                    if (temps && !recycleur && c.co2KPa() < 6) { gas.add(Substance.CO2, Gas.moles(6 / (RebirthConfig.AIR_CHUTE_MINUTES.get() * 60), vol)); m.setDirty(); }
                    continue;
                }
                double o = gas.get(Substance.O2), vise = Gas.moles(ROOM_O2_KPA, vol), budget = Math.max(nNormal * normal + nFill * fast, vise * 0.06);
                double plus = Math.min(Math.max(0, vise - o), budget); if (plus > 0) gas.add(Substance.O2, plus);
                double trop = o - vise * 1.08; if (trop > 0) gas.add(Substance.O2, -Math.min(trop, budget));
                double manque = Math.max(0, Gas.moles(ROOM_KPA, vol) - gas.total()), az = Math.min(manque, Math.max(budget, Gas.moles(ROOM_KPA, vol) * 0.06)); if (az > 0) gas.add(Substance.N2, az);
                double exces = gas.total() - Gas.moles(ROOM_KPA * 1.04, vol); if (exces > 0 && nFill == 0) { gas.add(Substance.N2, -Math.min(gas.get(Substance.N2) * 0.5, Math.min(exces, Gas.moles(ROOM_KPA, vol) * 0.03))); m.setDirty(); }   // après une extinction
                double co2 = gas.get(Substance.CO2) - Gas.moles(CO2_OK_KPA, vol); if (co2 > 0) gas.add(Substance.CO2, -Math.min(co2, Math.max(co2 * 0.2, 0.05)));
                if (plus > 0 || az > 0 || trop > 0 || co2 > 0) m.setDirty();
            }
        }
        roomsServed = served; roomsStarved = starved;
    }

    private static int niveau(double part) { return part <= 0.0005 ? 3 : part <= 0.10 ? 2 : part <= 0.25 ? 1 : 0; }
    /** Prévient l'équipage quand une réserve passe sous 25 %, 10 %, ou se vide. */
    private void alertes(MinecraftServer s, boolean elec) {
        if (aBord(s, Machines.Fusion.class)) {
            int n = niveau(combustible);
            if (n > nivCombustible) alerte(s, n == 3 ? "Plus de combustible : le réacteur s'éteint. Ouvrir les trappes extérieures depuis la console." : String.format(Locale.ROOT, "Combustible du réacteur à %.0f %% (%s). Ouvrir les trappes extérieures depuis la console.", combustible * 100, duree(combustible * RebirthConfig.COMBUSTIBLE_HEURES.get() * 60)), n > 1);
            nivCombustible = n;
        }
        int cap = waterCapacity(s);
        if (cap > 0) {
            int n = niveau(eau / (double) Math.min(cap, CUVE_MB));
            if (n > nivEau) alerte(s, n == 3 ? "Cuves d'eau vides : l'oxygène n'est plus produit, on vit sur la réserve. Rapporter de l'eau ou de la glace." : "Il reste " + duree(eau / soifParSeconde() / 60) + " d'eau. Rapporter de l'eau ou de la glace d'une planète.", n > 1);
            nivEau = n;
        }
        if (roomsServed > 0) {
            int n = niveau(partO2());
            if (n > nivAir) alerte(s, n == 3 ? "Réserve d'oxygène vide : l'air s'appauvrit dans tout le vaisseau." : String.format(Locale.ROOT, "Réserve d'oxygène à %.0f %% : %s.", partO2() * 100, cause(s, elec)), true);
            nivAir = n;
        }
    }
    /** Pourquoi la réserve d'oxygène baisse. */
    public String cause(MinecraftServer s, boolean elec) {
        return fuites > 0 ? "l'air fuit par la coque" : !elec ? "l'électrolyseur est arrêté" : eau <= 0 ? "il n'y a plus d'eau" : !recycleur ? "le recycleur de CO₂ est arrêté" : "elle se refait";
    }
    public String cause(MinecraftServer s) { return cause(s, marche(s, Machines.Electrolyzer.class)); }

    public static String duree(double minutes) {
        int m = (int) Math.max(0, Math.round(minutes)); return m >= 60 ? m / 60 + " h" + (m % 60 == 0 ? "" : String.format(Locale.ROOT, " %02d", m % 60)) : m + " min";
    }

    /** Joueurs qui jouent vraiment (ni créatif ni spectateur) : c'est leur présence qui fait passer le temps. */
    public static List<ServerPlayer> joueurs(MinecraftServer s) { List<ServerPlayer> l = new ArrayList<>(); for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!p.isCreative() && !p.isSpectator()) l.add(p); return l; }
    /** Tous ceux qui sont dans la dimension du vaisseau. */
    static List<ServerPlayer> equipage(MinecraftServer s) {
        List<ServerPlayer> l = new ArrayList<>(); String d = RebirthConfig.SPACE_DIMENSION.get();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level().dimension().location().toString().equals(d)) l.add(p);
        return l;
    }
    /** Annonce de bord : journal, console, et une ligne pour tout l'équipage. Loin du vaisseau, elle arrive en retard et abîmée. */
    public static void alerte(MinecraftServer s, String t, boolean grave) {
        Damage.event(s, t, grave ? "crit" : "power");
        fr.wecraft.rebirth.comms.Comms.diffuser(s, Component.literal("A.T.L.A.S.  ").withStyle(ChatFormatting.AQUA).append(Component.literal(t).withStyle(grave ? ChatFormatting.GOLD : ChatFormatting.GRAY)), grave);
    }

    /** Pièces actuellement ventilées (climatiseur). */
    public List<Compartment> ventilatedRooms() { return ventilated; }

    public String summary(MinecraftServer s) {
        return String.format(Locale.ROOT, "Combustible %.0f %%%s · réacteur %.0f %% · oxygène %.0f %% · azote %.0f %% · eau %d / %d seaux · %d pièce(s) ventilée(s)%s",
                combustible * 100, trappes ? " (trappes ouvertes)" : "", reacteur * 100, partO2() * 100, partN2() * 100, water(s) / 1000, waterCapacity(s) / 1000, roomsServed, fige ? " · réserves figées" : "");
    }

    /* ------------------------------------------------------------------ sauvegarde */

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
        t.putDouble("o2", o2); t.putDouble("n2", n2); t.putDouble("fuel", combustible); t.putDouble("reacteur", reacteur); t.putBoolean("trappes", trappes); t.putBoolean("fige", fige); t.putLong("joue", joue);
        ListTag l = new ListTag();
        for (String k : tanks) l.add(StringTag.valueOf(k));
        t.put("tanks", l);
        return t;
    }

    private static ShipStores load(CompoundTag t, HolderLookup.Provider r) {
        ShipStores s = new ShipStores();
        s.o2 = t.getDouble("o2"); s.n2 = t.getDouble("n2");
        s.combustible = t.contains("fuel") ? t.getDouble("fuel") : 1; s.reacteur = t.contains("reacteur") ? t.getDouble("reacteur") : 1; s.nivReacteur = usure(s.reacteur); s.trappes = t.getBoolean("trappes"); s.fige = t.getBoolean("fige"); s.joue = t.getLong("joue");
        for (var e : t.getList("tanks", 8)) s.tanks.add(e.getAsString());
        return s;
    }

    /* ------------------------------------------------------------------ tic */

    @net.neoforged.bus.api.SubscribeEvent
    public static void onTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        MinecraftServer srv = e.getServer();
        if (srv.getTickCount() % 20 == 0) get(srv).seconde(srv);
    }
    /** Auto-test : des secondes de jeu, comme si quelqu'un jouait. */
    public void avancer(MinecraftServer s, int n) { essai = true; for (int i = 0; i < n; i++) seconde(s); essai = false; }
    private boolean essai;
}

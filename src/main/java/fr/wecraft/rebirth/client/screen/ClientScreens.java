package fr.wecraft.rebirth.client.screen;

import fr.wecraft.rebirth.screen.ScreenPayloads;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;

/** État client des écrans : adresse de lecture seule et ouverture des ordinateurs. */
public final class ClientScreens {
    private static String displayUrl = "";
    private static final boolean MCEF = ModList.get().isLoaded("mcef");

    public static String displayUrl() {
        return displayUrl;
    }

    public static boolean mcefPresent() {
        return MCEF;
    }

    /** Navigateur prêt (MCEF installé et initialisé). */
    public static boolean browserReady() {
        return MCEF && McefSupport.ready();
    }

    public static void onDisplayUrl(ScreenPayloads.DisplayUrl p) {
        if (!p.url().equals(displayUrl) && MCEF) McefSupport.closeAll();
        displayUrl = p.url();
    }

    public static void onOpenComputer(ScreenPayloads.OpenComputer p) {
        Minecraft.getInstance().setScreen(new ComputerScreen(p));
    }

    /* Navigateurs d'ordinateur gardés ouverts après fermeture de l'interface (10 min, 4 au plus). */
    private static final java.util.LinkedHashMap<Long, BrowserView> PARKED = new java.util.LinkedHashMap<>();
    private static final java.util.Map<Long, Long> PARKED_AT = new java.util.HashMap<>();
    private static final java.util.Map<Long, String> LAST_PAGE = new java.util.HashMap<>();

    public static void park(net.minecraft.core.BlockPos pos, BrowserView v) {
        long k = pos.asLong();
        BrowserView old = PARKED.put(k, v);
        if (old != null && old != v) old.close();
        PARKED_AT.put(k, System.currentTimeMillis());
        while (PARKED.size() > 4) {
            long first = PARKED.keySet().iterator().next();
            PARKED.remove(first).close();
            PARKED_AT.remove(first);
        }
    }

    public static BrowserView takeParked(net.minecraft.core.BlockPos pos) {
        PARKED_AT.remove(pos.asLong());
        return PARKED.remove(pos.asLong());
    }

    public static void rememberPage(net.minecraft.core.BlockPos pos, String page) {
        LAST_PAGE.put(pos.asLong(), page);
    }

    public static String lastPage(net.minecraft.core.BlockPos pos) {
        return LAST_PAGE.get(pos.asLong());
    }

    public static void tick() {
        if (MCEF) McefSupport.tick();
        long now = System.currentTimeMillis();
        PARKED_AT.entrySet().removeIf(e -> {
            if (now - e.getValue() < 600_000L) return false;
            BrowserView v = PARKED.remove(e.getKey());
            if (v != null) v.close();
            return true;
        });
    }

    public static void clear() {
        displayUrl = "";
        PARKED.values().forEach(BrowserView::close);
        PARKED.clear();
        PARKED_AT.clear();
        LAST_PAGE.clear();
        if (MCEF) McefSupport.closeAll();
    }

    private ClientScreens() {}
}

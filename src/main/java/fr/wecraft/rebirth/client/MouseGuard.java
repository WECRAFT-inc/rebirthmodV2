package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * En jeu (aucun menu, fenêtre active), le pointeur doit être capturé et caché. Si un autre programme ou un mod le
 * relâche, il réapparaît et ne suit plus la vue (pointeur visible, désynchronisé du réticule) : on le recapture.
 */
public final class MouseGuard {
    private MouseGuard() {}

    private static int lastFix = -1000, ticks;
    private static final boolean AXIOM = net.neoforged.fml.ModList.get().isLoaded("axiom");

    static void tick(Minecraft mc) {
        ticks++;
        if (mc.screen != null || mc.player == null || !mc.isWindowActive() || mc.getOverlay() != null) return;
        // Axiom (et les éditeurs du même genre) montrent le pointeur exprès, hors menu : on ne s'en mêle pas
        if (AXIOM) return;
        // Pointeur relâché volontairement (vanilla ou un autre mod) : on respecte ; on ne corrige que l'incohérence
        // « capturé pour le jeu mais visible pour Windows »
        if (!mc.mouseHandler.isMouseGrabbed()) return;
        long win = mc.getWindow().getWindow();
        boolean hidden = GLFW.glfwGetInputMode(win, GLFW.GLFW_CURSOR) == GLFW.GLFW_CURSOR_DISABLED;
        if (mc.mouseHandler.isMouseGrabbed() && hidden) return;
        if (ticks - lastFix < 10) return;          // pas plus de deux fois par seconde
        lastFix = ticks;
        GLFW.glfwSetInputMode(win, GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
        if (GLFW.glfwRawMouseMotionSupported() && mc.options.rawMouseInput().get())
            GLFW.glfwSetInputMode(win, GLFW.GLFW_RAW_MOUSE_MOTION, GLFW.GLFW_TRUE);
        RebirthMod.LOGGER.info("Pointeur recapturé (il avait été relâché hors menu).");
    }
}

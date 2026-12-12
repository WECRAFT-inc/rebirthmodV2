package fr.wecraft.rebirth.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Effets visuels Rebirth : un post-traitement appliqué au monde (pas à l'interface) après son rendu.
 * Réglage « léger » : étalonnage (épaule douce sur les hautes lumières, contraste, ombres froides), vignette, grain,
 * légère aberration chromatique sur les bords. Réglage « complet » : en plus, un halo autour des sources lumineuses.
 * Derrière la visière d'un casque EVA, l'aberration et la vignette s'accentuent. Désactivé avec Iris / Oculus.
 */
public final class RebirthVisuals {
    private RebirthVisuals() {}

    private static PostChain chain;
    private static int loadedLevel = -1, width, height;
    private static boolean failed;
    private static int forced = -1;
    private static long frames;
    private static final boolean SHADER_PACKS = ModList.get() != null && (ModList.get().isLoaded("iris") || ModList.get().isLoaded("oculus"));

    /** Niveau voulu : 0 aucun, 1 léger, 2 complet. */
    public static int level() {
        if (forced >= 0) return forced;
        if (SHADER_PACKS) return 0;
        return RebirthClientConfig.SPEC.isLoaded() ? RebirthClientConfig.VISUALS.get() : 2;
    }

    public static void set(int lvl) {
        lvl = Math.max(0, Math.min(2, lvl));
        if (RebirthClientConfig.SPEC.isLoaded()) RebirthClientConfig.VISUALS.set(lvl);
        failed = false;
    }

    /** Auto-test : force un niveau (−1 = réglage du joueur). */
    public static void forceForTest(int lvl) { forced = lvl; failed = false; }

    public static boolean active() { return chain != null && !failed && frames > 0; }
    public static boolean failed() { return failed; }
    public static boolean shaderPacks() { return SHADER_PACKS; }

    public static void onRender(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        Minecraft mc = Minecraft.getInstance();
        int lvl = level();
        if (lvl == 0 || failed || mc.level == null) { close(); return; }
        try {
            int w = mc.getMainRenderTarget().width, h = mc.getMainRenderTarget().height;
            if (chain == null || loadedLevel != lvl) {
                close();
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        RebirthMod.id(lvl >= 2 ? "shaders/post/visuals_high.json" : "shaders/post/visuals_low.json"));
                loadedLevel = lvl;
                width = height = -1;
            }
            if (w != width || h != height) {
                chain.resize(w, h);
                width = w;
                height = h;
            }
            boolean visor = mc.player != null && mc.options.getCameraType().isFirstPerson()
                    && mc.player.getItemBySlot(EquipmentSlot.HEAD).is(fr.wecraft.rebirth.registry.ModItems.EVA_HELMET.get());
            chain.setUniform("Visor", visor ? 1f : 0f);
            chain.setUniform("Intensity", 1f);
            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            chain.process(e.getPartialTick().getGameTimeDeltaPartialTick(false));
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            frames++;
        } catch (Exception ex) {
            failed = true;
            RebirthMod.LOGGER.warn("REBIRTH_VISUALS_FAIL effets visuels désactivés : {}", ex.toString());
            close();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    private static void close() {
        if (chain != null) {
            chain.close();
            chain = null;
        }
        loadedLevel = -1;
    }
}

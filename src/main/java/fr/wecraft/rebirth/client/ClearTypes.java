package fr.wecraft.rebirth.client;

import java.util.function.Function;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Surfaces qu'on voit au travers (écrans transparents, vitres) : dessinées sans écrire dans la profondeur. Sinon tout ce
 * qui se trouve derrière et se dessine plus tard (bouclier, trou de ver, pluie, particules) serait découpé par la vitre.
 */
public final class ClearTypes extends RenderType {
    private ClearTypes() { super("rebirth_clear", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 256, false, true, () -> {}, () -> {}); }

    private static final Function<ResourceLocation, RenderType> SCREEN = Util.memoize(t -> create("rebirth_clear_screen", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP,
            VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder().setShaderState(RENDERTYPE_TEXT_SHADER)
                    .setTextureState(new TextureStateShard(t, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(LIGHTMAP).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    private static final Function<ResourceLocation, RenderType> GLASS = Util.memoize(t -> create("rebirth_clear_glass", DefaultVertexFormat.NEW_ENTITY,
            VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(t, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));

    /** Traits visibles à travers les blocs : l'aperçu d'une salle qui se montera derrière un mur. */
    public static final RenderType TRAITS = create("rebirth_traits", DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 1536, false, false,
            CompositeState.builder().setShaderState(RENDERTYPE_LINES_SHADER).setLineState(new LineStateShard(java.util.OptionalDouble.empty())).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(NO_DEPTH_TEST).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));

    public static RenderType screen(ResourceLocation tex) { return SCREEN.apply(tex); }
    public static RenderType glass(ResourceLocation tex) { return GLASS.apply(tex); }

    private static java.lang.reflect.Method inUse;
    private static Object api;
    private static boolean looked;

    /** Pack de shaders (Iris) actif : les étapes intermédiaires du rendu ne vont pas dans l'image affichée. */
    public static boolean shaderPack() {
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
            } catch (Throwable ignored) { api = null; }
        }
        if (api == null) return false;
        try { return (Boolean) inUse.invoke(api); } catch (Throwable t) { return false; }
    }
}

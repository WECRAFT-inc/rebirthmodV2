package fr.wecraft.rebirth.client;

import fr.wecraft.rebirth.identity.Corpulence;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Carrure des joueurs selon leur fiche d'identité : mince plus étroit, forte plus large (la taille, elle, est un vrai attribut). */
public final class CorpulenceRender {
    private CorpulenceRender() {}

    private static final float[] WIDTH = {0.9f, 1f, 1.12f};
    private static boolean pushed;

    public static void init() {
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre e) -> {
            Integer b = Corpulence.CLIENT.get(e.getEntity().getUUID());
            if (b == null || b == 1) return;
            float w = WIDTH[Math.max(0, Math.min(2, b))];
            e.getPoseStack().pushPose();
            e.getPoseStack().scale(w, 1f, w);
            pushed = true;
        });
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Post e) -> {
            if (!pushed) return;
            pushed = false;
            e.getPoseStack().popPose();
        });
    }
}

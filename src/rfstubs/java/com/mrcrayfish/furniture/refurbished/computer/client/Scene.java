package com.mrcrayfish.furniture.refurbished.computer.client;

/** Stub de compilation (API de Refurbished Furniture) : jamais inclus dans le mod. */
public abstract class Scene {
    public Scene() {
    }

    public abstract void updateWidgets(int contentStart, int contentTop);

    public abstract void render(net.minecraft.client.gui.GuiGraphics graphics, int mouseX, int mouseY, float partialTick);

    protected final <T extends net.minecraft.client.gui.components.events.GuiEventListener> T addWidget(T widget) {
        throw new UnsupportedOperationException();
    }
}

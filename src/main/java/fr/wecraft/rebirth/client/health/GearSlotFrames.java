package fr.wecraft.rebirth.client.health;

import fr.wecraft.rebirth.gravitycore.mixin.client.CreativeSlotWrapperAccessor;
import fr.wecraft.rebirth.health.Gear;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Cadres des emplacements puce et LIFEPACK (la texture de l'inventaire n'en prévoit pas à cet endroit). */
public final class GearSlotFrames {
    private GearSlotFrames() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener((ContainerScreenEvent.Render.Background e) -> {
            var screen = e.getContainerScreen();
            if (!(screen instanceof InventoryScreen) && !(screen instanceof CreativeModeInventoryScreen)) return;
            if (screen instanceof InventoryScreen && fr.wecraft.rebirth.client.ContainerStyle.enabledPublic()) return;
            GuiGraphics g = e.getGuiGraphics();
            for (Slot s : screen.getMenu().slots) {
                Slot t = s instanceof CreativeSlotWrapperAccessor w ? w.rebirth$target() : s;
                if (Gear.gearIndex(t) < 0 || !s.isActive() || s.x < -100) continue;
                int x = screen.getGuiLeft() + s.x - 1, y = screen.getGuiTop() + s.y - 1;
                g.fill(x, y, x + 18, y + 18, 0xFF8B8B8B);
                g.fill(x, y, x + 17, y + 1, 0xFF373737); g.fill(x, y, x + 1, y + 17, 0xFF373737);
                g.fill(x + 1, y + 17, x + 18, y + 18, 0xFFFFFFFF); g.fill(x + 17, y + 1, x + 18, y + 18, 0xFFFFFFFF);
            }
        });
    }
}

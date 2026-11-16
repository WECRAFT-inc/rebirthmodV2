package fr.wecraft.rebirth.compat.rf;

import com.mrcrayfish.furniture.refurbished.computer.Display;
import com.mrcrayfish.furniture.refurbished.computer.client.DisplayableProgram;
import com.mrcrayfish.furniture.refurbished.computer.client.Scene;

import fr.wecraft.rebirth.screen.ScreenPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Fenêtre du programme Meridian sur le bureau Refurbished : ouvre la console et la commande des écrans. Client seulement. */
public class MeridianProgramGraphics extends DisplayableProgram<MeridianProgram> {
    public MeridianProgramGraphics(MeridianProgram program) {
        super(program, 170, 84);
        setWindowOutlineColour(0xFF2A5560);
        setWindowTitleBarColour(0xFF0B1A22);
        setWindowTitleLabelColour(0xFF62E6F2);
        setWindowBackgroundColour(0xFF050A10);
        setScene(new Main(program));
    }

    public static void bind() {
        Display.get().bind(MeridianProgram.class, MeridianProgramGraphics::new);
    }

    private static final class Main extends Scene {
        private final Button open;
        private int x, y;

        Main(MeridianProgram program) {
            open = addWidget(Button.builder(Component.translatable("screen.rebirth.rf.open"),
                    b -> PacketDistributor.sendToServer(new ScreenPayloads.RequestComputer(program.getComputer().getComputerPos())))
                    .size(150, 20).build());
        }

        @Override
        public void updateWidgets(int contentStart, int contentTop) {
            x = contentStart;
            y = contentTop;
            open.setPosition(x + 10, y + 54);
        }

        @Override
        public void render(GuiGraphics g, int mx, int my, float pt) {
            var font = Minecraft.getInstance().font;
            g.drawString(font, "MERIDIAN", x + 10, y + 8, 0x62E6F2, false);
            g.drawWordWrap(font, Component.translatable("screen.rebirth.rf.desc"), x + 10, y + 22, 150, 0xA8C6CC);
        }
    }
}

package dev.xardas.nekorolibrary.client;

import java.util.List;

import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** A yes/no question in the look of the Nekoro screens. Escape answers no. */
public class FlatConfirmScreen extends Screen {
    private static final int W = 240;

    private final BooleanConsumer answer;
    private final Component text;
    private List<FormattedCharSequence> lines = List.of();

    public FlatConfirmScreen(BooleanConsumer answer, Component title, Component text) {
        super(title);
        this.answer = answer;
        this.text = text;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int boxH() {
        return 30 + lines.size() * 10 + 28;
    }

    @Override
    protected void init() {
        lines = font.split(text, W - 16);
        int top = (height - boxH()) / 2, y = top + boxH() - 24;
        addRenderableWidget(new FlatButton(width / 2 - 82, y, 80, 16, CommonComponents.GUI_YES, b -> answer.accept(true)));
        addRenderableWidget(new FlatButton(width / 2 + 2, y, 80, 16, CommonComponents.GUI_NO, b -> answer.accept(false)));
    }

    @Override
    public void onClose() {
        answer.accept(false);
    }

    /** The box and the text go between the background and the buttons. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int top = (height - boxH()) / 2, left = (width - W) / 2;
        FlatButton.box(g, FlatButton.DIALOG, left, top, W, boxH());
        g.drawCenteredString(font, title, width / 2, top + 10, 0xFFFFFF);
        int y = top + 26;
        for (FormattedCharSequence line : lines) {
            g.drawCenteredString(font, line, width / 2, y, 0xC0C0C0);
            y += 10;
        }
    }
}

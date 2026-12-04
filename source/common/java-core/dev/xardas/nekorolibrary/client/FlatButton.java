package dev.xardas.nekorolibrary.client;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A flat button in the look of the Nekoro screens (dark box, thin outline, lighter when pointed at) instead of the
 * gray vanilla button. With an icon it shows the item instead of the text, and the text becomes its tooltip.
 * The same class is copied into every Nekoro mod that has screens.
 * <p>
 * Boxes are GUI sprites in the shared namespace "nekoro" (textures/gui/sprites/flat/, written by
 * Tools\nekoro-flat-sprites\make_sprites.py), so one resource pack recolors the screens of all Nekoro mods.
 */
public class FlatButton extends AbstractButton {
    public static final ResourceLocation BUTTON = sprite("button"), BUTTON_HIGHLIGHTED = sprite("button_highlighted"),
            BUTTON_SELECTED = sprite("button_selected"), PANEL = sprite("panel"),
            PANEL_HIGHLIGHTED = sprite("panel_highlighted"), DIALOG = sprite("dialog"), ICON_BOX = sprite("icon_box"),
            CLOSE = sprite("close");
    private static final int CLOSE_SIZE = 6;

    private final Consumer<FlatButton> action;
    private ItemStack icon = ItemStack.EMPTY;
    private ResourceLocation symbolSprite;
    /** 0 = no frame, otherwise a frame of this color around the icon (switches that are on). */
    private int iconFrame;
    public boolean selected;

    public FlatButton(int x, int y, int width, int height, Component text, Consumer<FlatButton> action) {
        super(x, y, width, height, text);
        this.action = action;
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath("nekoro", "flat/" + name);
    }

    /** A box of the Nekoro screens: one of the sprites above, stretched to the size (the edge keeps its width). */
    public static void box(GuiGraphics g, ResourceLocation sprite, int x, int y, int width, int height) {
        g.blitSprite(sprite, x, y, width, height);
    }

    /** A square button with an item picture; the text shows when pointing at it. */
    public static FlatButton icon(int x, int y, int size, ItemStack icon, Component text, Consumer<FlatButton> action) {
        FlatButton b = new FlatButton(x, y, size, size, text, action);
        b.icon = icon;
        b.setTooltip(Tooltip.create(text));
        return b;
    }

    /** A square button with a short symbol ("?"); the tooltip tells what it does. */
    public static FlatButton symbol(int x, int y, int size, String symbol, Component tooltip, Consumer<FlatButton> action) {
        FlatButton b = new FlatButton(x, y, size, size, Component.literal(symbol), action);
        b.setTooltip(Tooltip.create(tooltip));
        return b;
    }

    /** The close button: a drawn X (a letter of the font does not sit in the middle), always the rightmost. */
    public static FlatButton close(int x, int y, int size, Component tooltip, Consumer<FlatButton> action) {
        FlatButton b = symbol(x, y, size, "X", tooltip, action);
        b.symbolSprite = CLOSE;
        return b;
    }

    /**
     * The x of the i-th square button counted from the right (0 = the rightmost, where the close button goes), for
     * a row that ends at right. Every Nekoro screen puts its small buttons in one row at the top right.
     */
    public static int fromRight(int right, int i, int size) {
        return right - size - i * (size + 2);
    }

    public void setIconFrame(int color) {
        this.iconFrame = color;
    }

    /** New text; for an icon button also the tooltip. */
    public void setText(Component text) {
        setMessage(text);
        if (!icon.isEmpty()) setTooltip(Tooltip.create(text));
    }

    @Override
    public void onPress() {
        action.accept(this);
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean hover = active && isHovered();
        int x = getX(), y = getY();
        box(g, selected ? BUTTON_SELECTED : hover ? BUTTON_HIGHLIGHTED : BUTTON, x, y, width, height);
        if (!icon.isEmpty()) {
            int ix = x + (width - 16) / 2, iy = y + (height - 16) / 2;
            g.renderItem(icon, ix, iy);
            // count, durability and what other mods draw there (QoL book labels show on its book switch)
            g.renderItemDecorations(net.minecraft.client.Minecraft.getInstance().font, icon, ix, iy);
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (iconFrame != 0) g.renderOutline(ix, iy, 16, 16, iconFrame);
            // a button that cannot be used now is dimmed
            if (!active) g.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xA0101018);
            g.pose().popPose();
            return;
        }
        if (symbolSprite != null) {
            g.blitSprite(symbolSprite, x + (width - CLOSE_SIZE) / 2, y + (height - CLOSE_SIZE) / 2, CLOSE_SIZE, CLOSE_SIZE);
            return;
        }
        var font = Minecraft.getInstance().font;
        g.drawCenteredString(font, getMessage(), x + width / 2, y + (height - 8) / 2, active ? 0xFFFFFF : 0x707070);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}

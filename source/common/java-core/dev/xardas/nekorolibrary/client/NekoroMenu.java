package dev.xardas.nekorolibrary.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * The common frame of the Nekoro menus (user, 2026-12-03): a top panel over the whole width ("Nekoro" above the side
 * panel, a short line, the small square buttons on the right), under it a side panel on the left with buttons that
 * switch to the Nekoro menus (NekoroMenus; the open one selected), an optional right panel, and the menu's own
 * content in the middle, cut off where
 * it would run under the panels and scrolled with the mouse wheel. Every menu has the same frame size, so the side
 * buttons never move when switching.
 */
public abstract class NekoroMenu extends Screen {
    public static final int MARGIN = 4, SIDE_W = 66, TOP_H = 26, GAP = 4, PAD = 6, BUTTON = 20;
    /** The width of the content area of every menu (smaller only when the game window is too narrow). */
    public static final int CONTENT_W = 452;
    /** The width of the optional panel on the right, under the top panel (rightPanel()). */
    public static final int RIGHT_W = 110;
    static final int NAV_H = 16, NAV_STEP = 18;

    /** Where Escape goes back to: the inventory when opened from its dot, the main menu screen for a sub-screen. */
    protected final Screen parent;
    /** Which menu this is (the selected side button); a sub-screen has the id of its main menu. */
    private final String menuId;
    protected int scroll;
    private int topButtons, rightButtons;

    protected NekoroMenu(Component title, String menuId, Screen parent) {
        super(title);
        this.menuId = menuId;
        this.parent = parent;
    }

    /** A main menu (not a sub-screen); its parent is where all menus go back to. */
    public interface Root { }

    // ----- what a menu gives

    /** Adds the menu's own buttons (use addTopButton for the square ones at the top). */
    protected void initMenu() { }

    /** The short line on the left of the top panel. */
    protected Component header() {
        return Component.empty();
    }

    /** The full height of the content, for scrolling; 0 = it always fits. */
    protected int contentHeight() {
        return 0;
    }

    /** Draws the content; it is cut off at the content area. Tooltips go through tooltip(...). */
    protected abstract void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick);

    /** Whether this menu has the panel on the right (for switches and other controls); it narrows the content. */
    protected boolean rightPanel() {
        return false;
    }

    /** After scrolling, for menus whose content has widgets. */
    protected void scrolled() { }

    // ----- the frame

    static int frameWidth(int width) {
        return Math.min(width - 2 * MARGIN, SIDE_W + GAP + 2 * PAD + CONTENT_W);
    }

    protected int frameLeft() {
        return (width - frameWidth(width)) / 2;
    }

    protected int frameRight() {
        return frameLeft() + frameWidth(width);
    }

    private int mainLeft() {
        return frameLeft() + SIDE_W + GAP;
    }

    /** The content area (inside the middle panel). */
    protected int contentLeft() {
        return mainLeft() + PAD;
    }

    protected int contentRight() {
        return frameRight() - PAD - (rightPanel() ? RIGHT_W + GAP : 0);
    }

    /** The inside of the right panel. */
    protected int rightLeft() {
        return frameRight() - RIGHT_W + 4;
    }

    protected int rightTop() {
        return MARGIN + TOP_H + GAP + 4;
    }

    protected int rightWidth() {
        return RIGHT_W - 8;
    }

    /** A button with text in the right panel, under those added before. */
    protected <T extends FlatButton> T addRightButton(T button) {
        button.setX(rightLeft());
        button.setY(rightTop() + NAV_STEP * rightButtons++);
        button.setWidth(rightWidth());
        button.setHeight(NAV_H);
        return addRenderableWidget(button);
    }

    protected int contentWidth() {
        return contentRight() - contentLeft();
    }

    protected int contentTop() {
        return MARGIN + TOP_H + GAP + PAD;
    }

    protected int contentBottom() {
        return height - MARGIN - PAD;
    }

    protected boolean inContent(double x, double y) {
        return x >= contentLeft() - PAD && x < contentRight() + PAD && y >= contentTop() - PAD && y < contentBottom() + PAD;
    }

    protected int maxScroll() {
        return Math.max(0, contentHeight() - (contentBottom() - contentTop()));
    }

    /** A square button in the top panel, the next one to the left of those added before (the X is the first). */
    protected <T extends FlatButton> T addTopButton(T button) {
        button.setX(FlatButton.fromRight(frameRight() - 3, topButtons++, BUTTON));
        button.setY(MARGIN + 3);
        return addRenderableWidget(button);
    }

    /** A square button for the top panel; addTopButton places it. */
    protected static FlatButton topIcon(ItemStack icon, Component text, Consumer<FlatButton> action) {
        return FlatButton.icon(0, 0, BUTTON, icon, text, action);
    }

    @Override
    protected final void init() {
        topButtons = 0;
        rightButtons = 0;
        addTopButton(FlatButton.close(0, 0, BUTTON, Component.translatable("nekoro.menu.close"), b -> onClose()));
        if (this instanceof Root) NekoroMenus.opened(menuId);
        int y = MARGIN + TOP_H + GAP + 4;
        for (String id : NekoroMenus.menuIds()) {
            FlatButton b = addRenderableWidget(new FlatButton(frameLeft() + 4, y, SIDE_W - 8, NAV_H,
                    Component.translatable("nekoro.menu." + id), button -> open(id)));
            b.selected = id.equals(menuId);
            y += NAV_STEP;
        }
        initMenu();
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    /** Another Nekoro menu, which goes back to where this one would. */
    private void open(String id) {
        if (id.equals(menuId)) {
            // from a sub-screen back to its main menu; on the main menu nothing to do
            if (!(this instanceof Root)) minecraft.setScreen(parent);
            return;
        }
        NekoroMenus.open(id, root());
    }

    /** Where the menus go back to: the parent of the main menu. */
    protected Screen root() {
        if (this instanceof Root) return parent;
        return parent instanceof NekoroMenu menu ? menu.root() : parent;
    }

    /** The parent of a screen that waits for the server to open a container window (see NekoroContainerMenu). */
    public static Screen parentOf(Screen screen) {
        return screen instanceof NekoroMenu menu ? menu.parent : null;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    /** The Nekoro menu key closes the menu again, unless a text box is being typed into. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (!(getFocused() instanceof net.minecraft.client.gui.components.EditBox) && MenuKey.closes(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll() > 0 && inContent(mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - (int) (scrollY * 12), 0, maxScroll());
            scrolled();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** The panels go between the background and the buttons. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        drawFrame(g, font, width, height, menuId, header(), FlatButton.fromRight(frameRight() - 3, topButtons - 1, BUTTON), rightPanel());
    }

    /** The three panels, the menu's name and the header line cut before the top buttons (also for container windows). */
    static void drawFrame(GuiGraphics g, net.minecraft.client.gui.Font font, int width, int height, String menuId, Component headerText, int topButtonsLeft, boolean rightPanel) {
        int left = (width - frameWidth(width)) / 2, right = left + frameWidth(width), main = left + SIDE_W + GAP, bottom = height - MARGIN;
        // the top panel runs over the whole width, so its buttons stay in place with or without the right panel
        FlatButton.box(g, FlatButton.PANEL, left, MARGIN, right - left, TOP_H);
        FlatButton.box(g, FlatButton.PANEL, left, MARGIN + TOP_H + GAP, SIDE_W, bottom - MARGIN - TOP_H - GAP);
        int mainRight = rightPanel ? right - RIGHT_W - GAP : right;
        FlatButton.box(g, FlatButton.PANEL, main, MARGIN + TOP_H + GAP, mainRight - main, bottom - MARGIN - TOP_H - GAP);
        if (rightPanel) FlatButton.box(g, FlatButton.PANEL, right - RIGHT_W, MARGIN + TOP_H + GAP, RIGHT_W, bottom - MARGIN - TOP_H - GAP);
        g.drawCenteredString(font, Component.literal("Nekoro"), left + SIDE_W / 2, MARGIN + (TOP_H - 8) / 2, 0xFFFFFF);
        List<FormattedCharSequence> header = font.split(headerText, Math.max(10, topButtonsLeft - 6 - main - 8));
        if (!header.isEmpty()) g.drawString(font, header.get(0), main + 8, MARGIN + (TOP_H - 8) / 2, 0xE0E0E0);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        scroll = Mth.clamp(scroll, 0, maxScroll());
        super.render(g, mouseX, mouseY, partialTick);
        g.enableScissor(contentLeft() - PAD + 1, contentTop() - PAD + 1, contentRight() + PAD - 1, contentBottom() + PAD - 1);
        renderContent(g, mouseX, mouseY, partialTick);
        g.disableScissor();
        int max = maxScroll();
        if (max > 0) {
            // a thin scroll bar at the right edge of the content panel
            int x = contentRight() + PAD - 3, top = contentTop() - PAD + 2, h = contentBottom() + PAD - 2 - top;
            int barH = Math.max(10, h * h / (h + max));
            int barY = top + (h - barH) * scroll / max;
            g.fill(x, barY, x + 1, barY + barH, 0xA0C0C0C0);
        }
    }

    /** Tooltip lines from components, drawn after everything else (outside the cut-off content area). */
    protected void tooltip(List<Component> lines) {
        List<FormattedCharSequence> out = new ArrayList<>();
        for (Component line : lines) out.add(line.getVisualOrderText());
        setTooltipForNextRenderPass(out);
    }

    public static void playClick() {
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(
                net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }
}

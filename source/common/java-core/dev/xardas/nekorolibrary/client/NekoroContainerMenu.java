package dev.xardas.nekorolibrary.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

/**
 * The frame of NekoroMenu for windows with slots (the shop, the collection): the same side panel with the menu
 * buttons, the top panel with a header line and square buttons, and the content panel in the middle. The slots of
 * the container keep their places from leftPos and topPos, which placeWindow sets inside the content area.
 * <p>
 * Opened from the menus, such a window first shows a WaitMenu with the same id while the server opens the container;
 * the window then goes back to that wait screen's parent (the inventory). Opened otherwise, Escape just closes it.
 */
public abstract class NekoroContainerMenu<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final int MARGIN = NekoroMenu.MARGIN, SIDE_W = NekoroMenu.SIDE_W, TOP_H = NekoroMenu.TOP_H,
            GAP = NekoroMenu.GAP, PAD = NekoroMenu.PAD, BUTTON = NekoroMenu.BUTTON;
    /** The width of the player's inventory (9 slots). */
    protected static final int INVENTORY_W = 9 * 18;

    /** Where Escape goes back to (the inventory when opened from a menu); null closes the window. */
    protected final Screen parent;
    private final String menuId;
    private int topButtons, rightButtons;

    protected NekoroContainerMenu(T menu, Inventory inventory, Component title, String menuId) {
        super(menu, inventory, title);
        this.menuId = menuId;
        this.parent = WaitMenu.parentFor(Minecraft.getInstance().screen, menuId);
        hideFtbSidebar(getClass());
    }

    private static final java.util.Set<Class<?>> SIDEBAR_HIDDEN = new java.util.HashSet<>();

    /**
     * FTB Library draws its sidebar buttons on every container screen, over the side panel. Its blacklist matches the
     * exact class name, so each window class is added once, before init. Without FTB Library nothing happens.
     */
    private static void hideFtbSidebar(Class<?> screenClass) {
        if (!SIDEBAR_HIDDEN.add(screenClass)) return;
        try {
            Class<?> api = Class.forName("dev.ftb.mods.ftblibrary.api.client.FTBLibraryClientApi");
            Object instance = api.getMethod("get").invoke(null);
            api.getMethod("addSidebarScreenBlacklist", String[].class).invoke(instance,
                    (Object) new String[]{screenClass.getName()});
        } catch (ClassNotFoundException ignored) {
            // FTB Library is not installed
        } catch (ReflectiveOperationException | LinkageError e) {
            org.slf4j.LoggerFactory.getLogger("nekorolibrary").debug("Could not hide the FTB sidebar", e);
        }
    }

    // ----- what a window gives

    /** Sets leftPos and topPos, the origin of the slots, from the content area. */
    protected abstract void placeWindow();

    /** Adds the window's own widgets (use addTopButton for the square ones at the top). */
    protected void initMenu() { }

    /** The short line on the left of the top panel. */
    protected Component header() {
        return Component.empty();
    }

    /** Whether this window has the panel on the right (for switches and other controls); it narrows the content. */
    protected boolean rightPanel() {
        return false;
    }

    /** Draws the content behind the slots and items (screen coordinates). */
    protected abstract void renderContent(GuiGraphics g, float partialTick, int mouseX, int mouseY);

    // ----- the frame, as in NekoroMenu

    protected int frameLeft() {
        return (width - NekoroMenu.frameWidth(width)) / 2;
    }

    protected int frameRight() {
        return frameLeft() + NekoroMenu.frameWidth(width);
    }

    protected int contentLeft() {
        return frameLeft() + SIDE_W + GAP + PAD;
    }

    protected int contentRight() {
        return frameRight() - PAD - (rightPanel() ? NekoroMenu.RIGHT_W + GAP : 0);
    }

    /** The inside of the right panel. */
    protected int rightLeft() {
        return frameRight() - NekoroMenu.RIGHT_W + 4;
    }

    protected int rightTop() {
        return MARGIN + TOP_H + GAP + 4;
    }

    protected int rightWidth() {
        return NekoroMenu.RIGHT_W - 8;
    }

    /** A button with text in the right panel, under those added before. */
    protected <B extends FlatButton> B addRightButton(B button) {
        button.setX(rightLeft());
        button.setY(rightTop() + NekoroMenu.NAV_STEP * rightButtons++);
        button.setWidth(rightWidth());
        button.setHeight(NekoroMenu.NAV_H);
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

    /**
     * leftPos and topPos for a player inventory (slots from inventoryX, hotbar at hotbarY) at the bottom of the content,
     * centered together with extraRight pixels of the window's own things right of it.
     */
    protected void placeInventory(int inventoryX, int hotbarY, int extraRight) {
        int x = contentLeft() + (contentWidth() - INVENTORY_W - extraRight) / 2;
        leftPos = x + 1 - inventoryX;
        topPos = contentBottom() - 17 - hotbarY;
    }

    /** The x of the next square button of the top panel, from the right (0 is the X). */
    protected int topButtonX(int i) {
        return FlatButton.fromRight(frameRight() - 3, i, BUTTON);
    }

    /** A square button in the top panel, the next one to the left of those added before (the X is the first). */
    protected <B extends FlatButton> B addTopButton(B button) {
        button.setX(topButtonX(topButtons++));
        button.setY(MARGIN + 3);
        return addRenderableWidget(button);
    }

    @Override
    protected final void init() {
        super.init();
        placeWindow();
        topButtons = 0;
        rightButtons = 0;
        addTopButton(FlatButton.close(0, 0, BUTTON, Component.translatable("nekoro.menu.close"), b -> onClose()));
        NekoroMenus.opened(menuId);
        int y = MARGIN + TOP_H + GAP + 4;
        for (String id : NekoroMenus.menuIds()) {
            FlatButton b = addRenderableWidget(new FlatButton(frameLeft() + 4, y, SIDE_W - 8, NekoroMenu.NAV_H,
                    Component.translatable("nekoro.menu." + id), button -> open(id)));
            b.selected = id.equals(menuId);
            y += NekoroMenu.NAV_STEP;
        }
        initMenu();
    }

    /** Another Nekoro menu: this window closes first, and the other one goes back where this one would. */
    private void open(String id) {
        if (id.equals(menuId)) return;
        Screen back = parent;
        closeQuietly();
        if (!NekoroMenus.open(id, back)) minecraft.setScreen(back);
    }

    /**
     * Closes the container on the server without the screen going to null in between: that would grab the mouse
     * for a moment and put the cursor in the middle of the screen.
     */
    private void closeQuietly() {
        minecraft.player.connection.send(new ServerboundContainerClosePacket(menu.containerId));
        minecraft.player.containerMenu = minecraft.player.inventoryMenu;
    }

    /** The Nekoro menu key closes the window, like the other Nekoro menus. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!(getFocused() instanceof net.minecraft.client.gui.components.EditBox) && MenuKey.closes(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (parent == null) {
            super.onClose();
            return;
        }
        closeQuietly();
        minecraft.setScreen(parent);
    }

    /** The blurred game behind the window, like the other menus (container screens only darken it). */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBlurredBackground(partialTick);
        renderMenuBackground(g);
        renderBg(g, partialTick, mouseX, mouseY);
    }

    /** Only a click outside the whole frame counts as outside (dropping a carried item). */
    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return mouseX < frameLeft() || mouseX >= frameRight() || mouseY < MARGIN || mouseY >= height - MARGIN;
    }

    /** The panels, then the window's content; slots and items come after. */
    @Override
    protected final void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        NekoroMenu.drawFrame(g, font, width, height, menuId, header(), topButtonX(topButtons - 1), rightPanel());
        renderContent(g, partialTick, mouseX, mouseY);
    }

    /** The empty boxes under the slots of the container, for windows that draw no texture under them. */
    protected void renderSlotBoxes(GuiGraphics g) {
        for (Slot slot : menu.slots) {
            FlatButton.box(g, FlatButton.ICON_BOX, leftPos + slot.x - 1, topPos + slot.y - 1, 18, 18);
        }
    }

    /** No titles drawn by the container screen: the frame shows the menu's name. */
    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) { }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

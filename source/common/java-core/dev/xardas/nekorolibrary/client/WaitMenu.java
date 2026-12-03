package dev.xardas.nekorolibrary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A menu's place in the frame while the server opens its container window (the shop, the collection): the same
 * frame with that menu selected, so switching to it does not flicker. The container window (NekoroContainerMenu)
 * takes its parent when it opens.
 */
public class WaitMenu extends NekoroMenu implements NekoroMenu.Root {
    private final String id;

    public WaitMenu(Component title, String menuId, Screen parent) {
        super(title, menuId, parent);
        this.id = menuId;
    }

    /** Where a container window of the menu goes back to: the parent of the wait screen open now, else nowhere. */
    static Screen parentFor(Screen current, String menuId) {
        return current instanceof WaitMenu wait && wait.id.equals(menuId) ? wait.parent : null;
    }

    @Override
    protected void renderContent(GuiGraphics g, int mouseX, int mouseY, float partialTick) { }
}

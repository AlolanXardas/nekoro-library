package dev.xardas.nekorolibrary.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import dev.xardas.nekorolibrary.mixin.client.AbstractContainerScreenAccessor;

/** The Nekoro menu dots next to the player in the survival inventory; each loader calls these from its screen events. */
public final class InventoryDots {
    private InventoryDots() { }

    private static int[] corner(Screen screen) {
        if (!(screen instanceof InventoryScreen inventory)) return null;
        AbstractContainerScreenAccessor box = (AbstractContainerScreenAccessor) inventory;
        return new int[] {box.nekorolibrary$leftPos(), box.nekorolibrary$topPos()};
    }

    public static void render(Screen screen, GuiGraphics g, int mouseX, int mouseY) {
        int[] p = corner(screen);
        if (p != null) NekoroMenus.renderDots(g, p[0], p[1], mouseX, mouseY);
    }

    /** True when the click opened a menu. */
    public static boolean click(Screen screen, double mouseX, double mouseY, int button) {
        int[] p = corner(screen);
        return p != null && NekoroMenus.clickDots(screen, p[0], p[1], mouseX, mouseY, button);
    }
}

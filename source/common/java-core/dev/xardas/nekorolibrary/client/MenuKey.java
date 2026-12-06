package dev.xardas.nekorolibrary.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * A key that opens the Nekoro menu used last, and closes it again (user, 2026-12-06). No default key, like every
 * Nekoro key; it is set in the Settings menu (right click on the menu dots switch) or in the game's controls.
 */
public final class MenuKey {
    public static final KeyMapping OPEN = new KeyMapping("key.nekorolibrary.open_menu", InputConstants.UNKNOWN.getValue(),
            "key.categories.nekorolibrary");

    private MenuKey() { }

    /** Every client tick, after the keys were read. */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        while (OPEN.consumeClick()) {
            if (mc.screen == null && mc.player != null) NekoroMenus.openLast(null);
        }
    }

    /** The key was pressed while a Nekoro menu is open: it closes the menu, like the inventory key does. */
    static boolean closes(int keyCode, int scanCode) {
        return !OPEN.isUnbound() && OPEN.matches(keyCode, scanCode);
    }
}

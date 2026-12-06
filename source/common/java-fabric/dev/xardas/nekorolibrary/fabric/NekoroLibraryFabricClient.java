package dev.xardas.nekorolibrary.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

import dev.xardas.nekorolibrary.client.InventoryDots;

/** Fabric client entry point: the inventory dots and the menu key. */
public final class NekoroLibraryFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(dev.xardas.nekorolibrary.client.MenuKey.OPEN);
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(
                client -> dev.xardas.nekorolibrary.client.MenuKey.tick());
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen)) return;
            ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> InventoryDots.render(s, graphics, mouseX, mouseY));
            ScreenMouseEvents.allowMouseClick(screen).register((s, mouseX, mouseY, button) -> !InventoryDots.click(s, mouseX, mouseY, button));
        });
    }
}

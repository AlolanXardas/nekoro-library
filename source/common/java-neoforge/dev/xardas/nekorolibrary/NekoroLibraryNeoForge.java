package dev.xardas.nekorolibrary;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import dev.xardas.nekorolibrary.client.InventoryDots;

/** NeoForge entry point: only client hooks (the inventory dots, the menu key). */
@Mod(NekoroLibrary.MOD_ID)
public final class NekoroLibraryNeoForge {
    public NekoroLibraryNeoForge(IEventBus modBus) {
        if (FMLEnvironment.dist.isClient()) Client.init(modBus);
    }

    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener((net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent event) ->
                    event.register(dev.xardas.nekorolibrary.client.MenuKey.OPEN));
            var bus = NeoForge.EVENT_BUS;
            bus.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) ->
                    dev.xardas.nekorolibrary.client.MenuKey.tick());
            bus.addListener((ScreenEvent.Render.Post event) -> InventoryDots.render(
                    event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY()));
            bus.addListener((ScreenEvent.MouseButtonPressed.Pre event) -> {
                if (InventoryDots.click(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) {
                    event.setCanceled(true);
                }
            });
        }
    }
}

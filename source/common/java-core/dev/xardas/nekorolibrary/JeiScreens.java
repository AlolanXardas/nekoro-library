package dev.xardas.nekorolibrary;

import dev.xardas.nekorolibrary.client.NekoroContainerMenu;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

/**
 * Hides JEI (item list, bookmarks) in the container menus (shop, collection): on the largest GUI scale it would
 * cover the right panel. A handler returning null only falls back to JEI's own handler for container screens, so
 * the window is reported as the whole screen instead: JEI then finds no room beside it. Only loaded by JEI.
 */
@JeiPlugin
public final class JeiScreens implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(NekoroLibrary.MOD_ID, "screens");
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiScreenHandler((Class) NekoroContainerMenu.class, screen -> wholeScreen((Screen) screen));
    }

    private static IGuiProperties wholeScreen(Screen screen) {
        // a screen asked before its first layout still has the size 0, which JEI rejects with an error in the log
        var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        int width = Math.max(1, screen.width > 0 ? screen.width : window.getGuiScaledWidth());
        int height = Math.max(1, screen.height > 0 ? screen.height : window.getGuiScaledHeight());
        return new IGuiProperties() {
            @Override public Class<? extends Screen> screenClass() { return screen.getClass(); }
            @Override public int guiLeft() { return 0; }
            @Override public int guiTop() { return 0; }
            @Override public int guiXSize() { return width; }
            @Override public int guiYSize() { return height; }
            @Override public int screenWidth() { return width; }
            @Override public int screenHeight() { return height; }
        };
    }
}

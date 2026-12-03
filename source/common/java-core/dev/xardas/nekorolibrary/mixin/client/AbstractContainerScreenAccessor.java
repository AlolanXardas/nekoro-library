package dev.xardas.nekorolibrary.mixin.client;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where the inventory window is, for the Nekoro menu dots. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int nekorolibrary$leftPos();

    @Accessor("topPos")
    int nekorolibrary$topPos();
}

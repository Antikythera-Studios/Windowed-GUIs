package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenSlotMixin
{
    @Inject(method = "extractSlot", at = @At("TAIL"))
    private void windowedguis$renderOverSlot(GuiGraphicsExtractor gg, Slot slot, int mouseX, int mouseY, CallbackInfo ci)
    {
        WindowManager.renderOverSlot(gg, slot);
    }
}

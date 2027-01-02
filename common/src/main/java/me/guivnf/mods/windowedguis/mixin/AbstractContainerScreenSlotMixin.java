package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenSlotMixin
{
    @Inject(method = "renderSlot", at = @At("TAIL"))
    private void windowedguis$renderOverSlot(PoseStack pose, Slot slot, CallbackInfo ci)
    {
        WindowManager.renderOverSlot(new GuiGraphics(pose), slot);
    }
}

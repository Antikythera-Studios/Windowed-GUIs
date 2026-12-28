package me.guivnf.mods.windowedguis.mixin;

import net.minecraft.client.gui.GuiGraphics;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenTooltipMixin
{
    @Inject(method = "findSlot", at = @At("HEAD"), cancellable = true)
    private void windowedguis$findSlotInWindows(double mx, double my, CallbackInfoReturnable<Slot> cir)
    {
        if ((Object) this instanceof DesktopScreen desktop) cir.setReturnValue(desktop.findSlotAt(mx, my));
    }

    @Inject(method = "renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;II)V",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$deferTooltip(GuiGraphics gg, int mx, int my, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow() && !WindowManager.isFinalTooltipPass())
        {
            ci.cancel();
        }
    }
}

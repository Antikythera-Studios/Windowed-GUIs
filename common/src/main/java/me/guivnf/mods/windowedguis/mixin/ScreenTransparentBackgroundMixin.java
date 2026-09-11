package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenTransparentBackgroundMixin
{
    @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void windowedguis$skipDimming(GuiGraphics gg, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow())
        {
            ci.cancel();
        }
    }
}

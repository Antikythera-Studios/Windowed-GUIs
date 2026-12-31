package me.guivnf.mods.windowedguis.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin
{
    @Inject(method = "extractBackground",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$skipBackground(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void windowedguis$skipDimming(GuiGraphicsExtractor gg, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }
}

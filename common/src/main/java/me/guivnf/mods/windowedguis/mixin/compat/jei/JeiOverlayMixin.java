package me.guivnf.mods.windowedguis.mixin.compat.jei;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mezz.jei.gui.events.GuiEventHandler", remap = false)
public class JeiOverlayMixin
{
    @Inject(method = "drawForScreen", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void windowedguis$skipScreenPassInWindow(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }

    @Inject(method = "drawForContainerScreen", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void windowedguis$skipContainerPassInWindow(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }

    @Inject(method = "drawForScreenBackground", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void windowedguis$skipScreenBackgroundInWindow(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }

    @Inject(method = "drawForScreenForeground", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void windowedguis$skipScreenForegroundInWindow(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }

    @Inject(method = "updateForScreenRender", at = @At("HEAD"), cancellable = true,
            remap = false, require = 0)
    private void windowedguis$skipScreenUpdateInWindow(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }
}

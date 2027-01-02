package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "mezz.jei.gui.elements.IconButton", remap = false)
public abstract class JeiIconButtonMixin
{
    @Inject(method = {"draw", "drawTooltips"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void windowedguis$onlyOnDesktop(CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow()) ci.cancel();
    }
}

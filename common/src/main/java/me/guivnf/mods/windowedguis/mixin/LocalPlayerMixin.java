package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin
{
    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void windowedguis$closeOnlyThisWindow(CallbackInfo ci)
    {
        if (WindowManager.isSuppressingClose() || WindowManager.closeActiveMenu()) ci.cancel();
    }
}

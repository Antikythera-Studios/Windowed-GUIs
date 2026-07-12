package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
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
    private void windowedguis$onCloseContainer(CallbackInfo ci)
    {
        try
        {
            LocalPlayer self = (LocalPlayer) (Object) this;
            boolean suppress = WindowManager.isSuppressingClose();
            WindowedGuisMod.debug(
                "[WG-client] LocalPlayer.closeContainer ENTRY containerMenu.id={} connection={} suppress={}",
                self.containerMenu != null ? self.containerMenu.containerId : -1,
                self.connection != null ? "OK" : "null",
                suppress);
            if (suppress)
            {
                ci.cancel();
            }
        }
        catch (Throwable ignored) {}
    }
}

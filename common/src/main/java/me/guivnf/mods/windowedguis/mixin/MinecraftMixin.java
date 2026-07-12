package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin
{
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void windowedguis$interceptSetScreen(Screen incoming, CallbackInfo ci)
    {
        if (incoming instanceof AbstractContainerScreen<?> containerScreen)
        {
            if (WindowManager.interceptOpen(containerScreen))
            {
                ci.cancel();
            }
        }
    }
}

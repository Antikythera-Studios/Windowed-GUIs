package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.client.window.WindowScissor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RenderSystem.class, remap = false)
public abstract class RenderSystemMixin
{
    @Inject(method = {"enableScissor", "m_69488_"}, at = @At("HEAD"), cancellable = true)
    private static void windowedguis$clipInsideWindow(int x, int y, int width, int height, CallbackInfo ci)
    {
        if (WindowScissor.apply(x, y, width, height)) ci.cancel();
    }

    @Inject(method = {"disableScissor", "m_69471_"}, at = @At("HEAD"), cancellable = true)
    private static void windowedguis$stopClippingInsideWindow(CallbackInfo ci)
    {
        if (WindowScissor.release()) ci.cancel();
    }
}

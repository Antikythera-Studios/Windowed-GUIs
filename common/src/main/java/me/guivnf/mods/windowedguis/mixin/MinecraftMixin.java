package me.guivnf.mods.windowedguis.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import me.guivnf.mods.windowedguis.client.draw.Offscreen;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.ScreenContext;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin
{
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void windowedguis$interceptSetScreen(Screen incoming, CallbackInfo ci)
    {
        boolean handled = false;
        if (incoming instanceof DesktopScreen) ScreenContext.leave();
        else if (incoming instanceof AbstractContainerScreen<?> screen) handled = WindowManager.interceptOpen(screen);
        else if (incoming == null) handled = WindowManager.interceptScreenClose();
        else ScreenContext.leave();
        if (handled) ci.cancel();
    }

    @Inject(method = "getMainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void windowedguis$drawOffscreen(CallbackInfoReturnable<RenderTarget> cir)
    {
        if (Offscreen.target() != null) cir.setReturnValue(Offscreen.target());
    }
}

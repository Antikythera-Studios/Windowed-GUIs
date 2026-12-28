package me.guivnf.mods.windowedguis.mixin;

import net.minecraft.client.gui.GuiGraphics;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin
{
    @Unique
    private static final String FILL_GRADIENT = "Lnet/minecraft/client/gui/GuiGraphics;fillGradient(IIIIII)V";

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V",
            at = @At("HEAD"), cancellable = true)
    private void windowedguis$skipBackground(GuiGraphics gg, CallbackInfo ci)
    {
        if (WindowManager.isRenderingInWindow())
        {
            ci.cancel();
        }
    }

    @ModifyArg(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V",
               at = @At(value = "INVOKE", target = FILL_GRADIENT), index = 4)
    private int windowedguis$clearDesktopTop(int color)
    {
        return (Object) this instanceof DesktopScreen ? 0 : color;
    }

    @ModifyArg(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V",
               at = @At(value = "INVOKE", target = FILL_GRADIENT), index = 5)
    private int windowedguis$clearDesktopBottom(int color)
    {
        return (Object) this instanceof DesktopScreen ? 0 : color;
    }
}

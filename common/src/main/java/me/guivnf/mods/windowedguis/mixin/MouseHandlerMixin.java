package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouseHandler.class, priority = 500)
public abstract class MouseHandlerMixin
{
    @Unique
    private static final String DISPATCH = "Lnet/minecraft/client/gui/screens/Screen;"
        + "wrapScreenError(Ljava/lang/Runnable;Ljava/lang/String;Ljava/lang/String;)V";

    @Shadow @Final private Minecraft minecraft;
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow private int activeButton;

    @Unique
    private double windowedguis$scaleX(double value)
    {
        return value * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
    }

    @Unique
    private double windowedguis$scaleY(double value)
    {
        return value * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
    }

    @Inject(method = "onPress", at = @At(value = "INVOKE", target = DISPATCH, ordinal = 0), cancellable = true)
    private void windowedguis$press(long window, int button, int action, int mods, CallbackInfo ci)
    {
        double mx = windowedguis$scaleX(xpos);
        double my = windowedguis$scaleY(ypos);
        if (!(minecraft.screen instanceof DesktopScreen desktop) || !desktop.ownsMouse(mx, my)) return;
        desktop.mouseClicked(mx, my, button);
        ci.cancel();
    }

    @Inject(method = "onPress", at = @At(value = "INVOKE", target = DISPATCH, ordinal = 1), cancellable = true)
    private void windowedguis$release(long window, int button, int action, int mods, CallbackInfo ci)
    {
        if (!(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isMouseCaptured()) return;
        desktop.mouseReleased(windowedguis$scaleX(xpos), windowedguis$scaleY(ypos), button);
        ci.cancel();
    }

    @Inject(method = "onMove", at = @At(value = "INVOKE", target = DISPATCH, ordinal = 1))
    private void windowedguis$drag(long window, double x, double y, CallbackInfo ci)
    {
        if (!(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isMouseCaptured()) return;
        desktop.mouseDragged(windowedguis$scaleX(x), windowedguis$scaleY(y), activeButton,
            windowedguis$scaleX(x - xpos), windowedguis$scaleY(y - ypos));
    }

    @ModifyArg(method = "onMove", at = @At(value = "INVOKE", target = DISPATCH, ordinal = 1), index = 0)
    private Runnable windowedguis$claimDrag(Runnable dispatch)
    {
        return minecraft.screen instanceof DesktopScreen desktop && desktop.isMouseCaptured() ? () -> {} : dispatch;
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void windowedguis$scroll(long window, double horizontal, double vertical, CallbackInfo ci)
    {
        double mx = windowedguis$scaleX(xpos);
        double my = windowedguis$scaleY(ypos);
        if (window != minecraft.getWindow().getWindow() || minecraft.getOverlay() != null
            || !(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isOverOwnArea(mx, my)) return;
        double amount = Minecraft.ON_OSX && vertical == 0 ? horizontal : vertical;
        if (minecraft.options.discreteMouseScroll().get()) amount = Math.signum(amount);
        desktop.mouseScrolled(mx, my, amount * minecraft.options.mouseWheelSensitivity().get());
        ci.cancel();
    }
}

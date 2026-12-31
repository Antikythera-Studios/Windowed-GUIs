package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MouseHandler.class, priority = 500)
public abstract class MouseHandlerMixin
{
    @Unique private static final long DOUBLE_CLICK_MS = 250;

    @Shadow @Final private Minecraft minecraft;
    @Shadow private double xpos;
    @Shadow private double ypos;
    @Shadow private MouseButtonInfo activeButton;
    @Shadow private double accumulatedDX;
    @Shadow private double accumulatedDY;

    @Unique private MouseButtonInfo windowedguis$button;
    @Unique private long windowedguis$lastClick;
    @Unique private int windowedguis$lastButton;

    @Unique
    private double windowedguis$x()
    {
        return MouseHandler.getScaledXPos(minecraft.getWindow(), xpos);
    }

    @Unique
    private double windowedguis$y()
    {
        return MouseHandler.getScaledYPos(minecraft.getWindow(), ypos);
    }

    @Unique
    private MouseButtonEvent windowedguis$event(MouseButtonInfo button)
    {
        return new MouseButtonEvent(windowedguis$x(), windowedguis$y(), button);
    }

    @Inject(method = "simulateRightClick", at = @At("RETURN"))
    private void windowedguis$rememberButton(MouseButtonInfo info, boolean pressed, CallbackInfoReturnable<MouseButtonInfo> cir)
    {
        windowedguis$button = cir.getReturnValue();
    }

    @Inject(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;afterMouseAction()V"), cancellable = true)
    private void windowedguis$press(long window, MouseButtonInfo info, int action, CallbackInfo ci)
    {
        if (!(minecraft.screen instanceof DesktopScreen desktop) || !desktop.ownsMouse(windowedguis$x(), windowedguis$y())) return;
        long now = Util.getMillis();
        int button = windowedguis$button.button();
        boolean doubleClick = now - windowedguis$lastClick < DOUBLE_CLICK_MS && button == windowedguis$lastButton;
        desktop.afterMouseAction();
        if (desktop.mouseClicked(windowedguis$event(windowedguis$button), doubleClick))
        {
            windowedguis$lastClick = now;
            windowedguis$lastButton = button;
        }
        ci.cancel();
    }

    @Inject(method = "onButton", at = @At(value = "NEW", target = "Lnet/minecraft/client/input/MouseButtonEvent;"), cancellable = true)
    private void windowedguis$release(long window, MouseButtonInfo info, int action, CallbackInfo ci)
    {
        if (action != GLFW.GLFW_RELEASE || !(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isMouseCaptured()) return;
        desktop.mouseReleased(windowedguis$event(windowedguis$button));
        ci.cancel();
    }

    @Inject(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D"), cancellable = true)
    private void windowedguis$drag(CallbackInfo ci)
    {
        if (!(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isMouseCaptured()) return;
        double dx = MouseHandler.getScaledXPos(minecraft.getWindow(), accumulatedDX);
        double dy = MouseHandler.getScaledYPos(minecraft.getWindow(), accumulatedDY);
        accumulatedDX = 0.0;
        accumulatedDY = 0.0;
        desktop.mouseDragged(windowedguis$event(activeButton), dx, dy);
        desktop.afterMouseMove();
        ci.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void windowedguis$scroll(long window, double horizontal, double vertical, CallbackInfo ci)
    {
        double mx = windowedguis$x();
        double my = windowedguis$y();
        if (window != minecraft.getWindow().handle() || minecraft.getOverlay() != null
            || !(minecraft.screen instanceof DesktopScreen desktop) || !desktop.isOverOwnArea(mx, my)) return;
        boolean discrete = minecraft.options.discreteMouseScroll().get();
        double sensitivity = minecraft.options.mouseWheelSensitivity().get();
        minecraft.getFramerateLimitTracker().onInputReceived();
        desktop.mouseScrolled(mx, my, (discrete ? Math.signum(horizontal) : horizontal) * sensitivity,
            (discrete ? Math.signum(vertical) : vertical) * sensitivity);
        desktop.afterMouseAction();
        ci.cancel();
    }
}

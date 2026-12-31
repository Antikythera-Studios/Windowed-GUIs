package me.guivnf.mods.windowedguis.client.compat.fabric;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.BooleanSupplier;

public final class ScreenEventBridgeImpl
{
    private ScreenEventBridgeImpl() {}

    public static Screen opening(Screen current, Screen incoming)
    {
        return incoming;
    }

    public static void beforeRender(Screen screen, GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        ScreenEvents.beforeRender(screen).invoker().beforeRender(screen, gg, mouseX, mouseY, partial);
    }

    public static void closing(Screen screen)
    {
        ScreenEvents.remove(screen).invoker().onRemove(screen);
    }

    public static boolean mouseClicked(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseClick(screen).invoker().allowMouseClick(screen, mx, my, button)) return true;
        ScreenMouseEvents.beforeMouseClick(screen).invoker().beforeMouseClick(screen, mx, my, button);
        boolean handled = action.getAsBoolean();
        ScreenMouseEvents.afterMouseClick(screen).invoker().afterMouseClick(screen, mx, my, button);
        return handled;
    }

    public static boolean mouseReleased(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseRelease(screen).invoker().allowMouseRelease(screen, mx, my, button)) return true;
        ScreenMouseEvents.beforeMouseRelease(screen).invoker().beforeMouseRelease(screen, mx, my, button);
        boolean handled = action.getAsBoolean();
        ScreenMouseEvents.afterMouseRelease(screen).invoker().afterMouseRelease(screen, mx, my, button);
        return handled;
    }

    public static boolean mouseDragged(Screen screen, double mx, double my, int button, double dx, double dy, BooleanSupplier action)
    {
        return action.getAsBoolean();
    }

    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseScroll(screen).invoker().allowMouseScroll(screen, mx, my, dx, delta)) return true;
        ScreenMouseEvents.beforeMouseScroll(screen).invoker().beforeMouseScroll(screen, mx, my, dx, delta);
        boolean handled = action.getAsBoolean();
        ScreenMouseEvents.afterMouseScroll(screen).invoker().afterMouseScroll(screen, mx, my, dx, delta);
        return handled;
    }

    public static boolean keyPressed(Screen screen, int key, int scancode, int mods)
    {
        if (!ScreenKeyboardEvents.allowKeyPress(screen).invoker().allowKeyPress(screen, key, scancode, mods)) return true;
        ScreenKeyboardEvents.beforeKeyPress(screen).invoker().beforeKeyPress(screen, key, scancode, mods);
        boolean handled = screen.keyPressed(key, scancode, mods);
        ScreenKeyboardEvents.afterKeyPress(screen).invoker().afterKeyPress(screen, key, scancode, mods);
        return handled;
    }

    public static boolean keyReleased(Screen screen, int key, int scancode, int mods)
    {
        if (!ScreenKeyboardEvents.allowKeyRelease(screen).invoker().allowKeyRelease(screen, key, scancode, mods)) return true;
        ScreenKeyboardEvents.beforeKeyRelease(screen).invoker().beforeKeyRelease(screen, key, scancode, mods);
        boolean handled = screen.keyReleased(key, scancode, mods);
        ScreenKeyboardEvents.afterKeyRelease(screen).invoker().afterKeyRelease(screen, key, scancode, mods);
        return handled;
    }

    public static boolean charTyped(Screen screen, char c, int mods)
    {
        return screen.charTyped(c, mods);
    }
}

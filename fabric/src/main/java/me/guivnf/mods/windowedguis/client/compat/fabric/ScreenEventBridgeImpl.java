package me.guivnf.mods.windowedguis.client.compat.fabric;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.function.BooleanSupplier;

public final class ScreenEventBridgeImpl
{
    private ScreenEventBridgeImpl() {}

    public static Screen opening(Screen current, Screen incoming)
    {
        return incoming;
    }

    public static void beforeRender(Screen screen, GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        ScreenEvents.beforeExtract(screen).invoker().beforeExtract(screen, gg, mouseX, mouseY, partial);
    }

    public static void closing(Screen screen)
    {
        ScreenEvents.remove(screen).invoker().onRemove(screen);
    }

    public static boolean mouseClicked(Screen screen, MouseButtonEvent event, boolean doubleClick, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseClick(screen).invoker().allowMouseClick(screen, event)) return true;
        ScreenMouseEvents.beforeMouseClick(screen).invoker().beforeMouseClick(screen, event);
        boolean handled = action.getAsBoolean();
        return ScreenMouseEvents.afterMouseClick(screen).invoker().afterMouseClick(screen, event, handled) || handled;
    }

    public static boolean mouseReleased(Screen screen, MouseButtonEvent event, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseRelease(screen).invoker().allowMouseRelease(screen, event)) return true;
        ScreenMouseEvents.beforeMouseRelease(screen).invoker().beforeMouseRelease(screen, event);
        boolean handled = action.getAsBoolean();
        return ScreenMouseEvents.afterMouseRelease(screen).invoker().afterMouseRelease(screen, event, handled) || handled;
    }

    public static boolean mouseDragged(Screen screen, MouseButtonEvent event, double dx, double dy, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseDrag(screen).invoker().allowMouseDrag(screen, event, dx, dy)) return true;
        ScreenMouseEvents.beforeMouseDrag(screen).invoker().beforeMouseDrag(screen, event, dx, dy);
        boolean handled = action.getAsBoolean();
        return ScreenMouseEvents.afterMouseDrag(screen).invoker().afterMouseDrag(screen, event, dx, dy, handled) || handled;
    }

    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        if (!ScreenMouseEvents.allowMouseScroll(screen).invoker().allowMouseScroll(screen, mx, my, dx, delta)) return true;
        ScreenMouseEvents.beforeMouseScroll(screen).invoker().beforeMouseScroll(screen, mx, my, dx, delta);
        boolean handled = action.getAsBoolean();
        return ScreenMouseEvents.afterMouseScroll(screen).invoker().afterMouseScroll(screen, mx, my, dx, delta, handled) || handled;
    }

    public static boolean keyPressed(Screen screen, KeyEvent event)
    {
        if (!ScreenKeyboardEvents.allowKeyPress(screen).invoker().allowKeyPress(screen, event)) return true;
        ScreenKeyboardEvents.beforeKeyPress(screen).invoker().beforeKeyPress(screen, event);
        boolean handled = screen.keyPressed(event);
        ScreenKeyboardEvents.afterKeyPress(screen).invoker().afterKeyPress(screen, event);
        return handled;
    }

    public static boolean keyReleased(Screen screen, KeyEvent event)
    {
        if (!ScreenKeyboardEvents.allowKeyRelease(screen).invoker().allowKeyRelease(screen, event)) return true;
        ScreenKeyboardEvents.beforeKeyRelease(screen).invoker().beforeKeyRelease(screen, event);
        boolean handled = screen.keyReleased(event);
        ScreenKeyboardEvents.afterKeyRelease(screen).invoker().afterKeyRelease(screen, event);
        return handled;
    }

    public static boolean charTyped(Screen screen, CharacterEvent event)
    {
        return screen.charTyped(event);
    }
}

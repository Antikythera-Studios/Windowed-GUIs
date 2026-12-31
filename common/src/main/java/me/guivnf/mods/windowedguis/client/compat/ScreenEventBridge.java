package me.guivnf.mods.windowedguis.client.compat;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.function.BooleanSupplier;

public final class ScreenEventBridge
{
    private ScreenEventBridge() {}

    @ExpectPlatform
    public static Screen opening(Screen current, Screen incoming)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void beforeRender(Screen screen, GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void closing(Screen screen)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseClicked(Screen screen, MouseButtonEvent event, boolean doubleClick, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseReleased(Screen screen, MouseButtonEvent event, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseDragged(Screen screen, MouseButtonEvent event, double dx, double dy, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean keyPressed(Screen screen, KeyEvent event)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean keyReleased(Screen screen, KeyEvent event)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean charTyped(Screen screen, CharacterEvent event)
    {
        throw new AssertionError();
    }
}

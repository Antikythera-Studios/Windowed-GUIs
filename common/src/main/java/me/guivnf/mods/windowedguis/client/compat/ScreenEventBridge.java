package me.guivnf.mods.windowedguis.client.compat;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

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
    public static void beforeRender(Screen screen, GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void closing(Screen screen)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseClicked(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseReleased(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseDragged(Screen screen, double mx, double my, int button, double dx, double dy, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean keyPressed(Screen screen, int key, int scancode, int mods)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean keyReleased(Screen screen, int key, int scancode, int mods)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean charTyped(Screen screen, char c, int mods)
    {
        throw new AssertionError();
    }
}

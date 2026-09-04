package me.guivnf.mods.windowedguis.client.compat;

import net.minecraft.client.gui.GuiGraphics;
import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenEventBridge
{
    private ScreenEventBridge() {}

    @ExpectPlatform
    public static void firePostRender(Screen screen, GuiGraphics stack, int mouseX, int mouseY, float partial)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void fireInit(Screen screen)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static void fireBackgroundDrawn(Screen screen, GuiGraphics stack)
    {
        throw new AssertionError();
    }

    @ExpectPlatform
    public static boolean fireMouseClicked(Screen screen, double mx, double my, int button)
    { throw new AssertionError(); }

    @ExpectPlatform
    public static boolean fireMouseReleased(Screen screen, double mx, double my, int button)
    { throw new AssertionError(); }

    @ExpectPlatform
    public static boolean fireMouseScroll(Screen screen, double mx, double my, double delta)
    { throw new AssertionError(); }

    @ExpectPlatform
    public static boolean fireKeyPressed(Screen screen, int keyCode, int scanCode, int modifiers)
    { throw new AssertionError(); }

    @ExpectPlatform
    public static boolean fireKeyReleased(Screen screen, int keyCode, int scanCode, int modifiers)
    { throw new AssertionError(); }

    @ExpectPlatform
    public static boolean fireCharTyped(Screen screen, char codePoint, int modifiers)
    { throw new AssertionError(); }
}

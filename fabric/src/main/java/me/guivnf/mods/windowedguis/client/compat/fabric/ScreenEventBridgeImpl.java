package me.guivnf.mods.windowedguis.client.compat.fabric;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

public final class ScreenEventBridgeImpl
{
    private ScreenEventBridgeImpl() {}

    public static void firePostRender(Screen screen, GuiGraphics stack, int mouseX, int mouseY, float partial)
    {

    }

    public static void fireInit(Screen screen)
    {

    }

    public static void fireBackgroundDrawn(Screen screen, GuiGraphics stack)
    {

    }

    public static boolean fireMouseClicked(Screen s, double mx, double my, int b) { return false; }
    public static boolean fireMouseReleased(Screen s, double mx, double my, int b) { return false; }
    public static boolean fireMouseScroll(Screen s, double mx, double my, double d) { return false; }
    public static boolean fireKeyPressed(Screen s, int k, int sc, int m) { return false; }
    public static boolean fireKeyReleased(Screen s, int k, int sc, int m) { return false; }
    public static boolean fireCharTyped(Screen s, char cp, int m) { return false; }
}

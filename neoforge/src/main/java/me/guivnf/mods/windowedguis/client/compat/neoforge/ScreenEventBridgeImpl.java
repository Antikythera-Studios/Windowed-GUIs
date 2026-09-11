package me.guivnf.mods.windowedguis.client.compat.neoforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class ScreenEventBridgeImpl
{

    private static final Consumer<GuiEventListener> NOOP = l -> {};

    private ScreenEventBridgeImpl() {}

    private static int postRenderCounter = 0;
    public static void firePostRender(Screen screen, GuiGraphics stack, int mouseX, int mouseY, float partial)
    {
        try
        {
            if (postRenderCounter++ % 200 == 0)
            {
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-compat] firePostRender screen={} w={} h={} mc.screen={}",
                    screen.getClass().getSimpleName(), screen.width, screen.height,
                    net.minecraft.client.Minecraft.getInstance().screen != null
                        ? net.minecraft.client.Minecraft.getInstance().screen.getClass().getSimpleName()
                        : "null");
            }
            NeoForge.EVENT_BUS.post(
                new ScreenEvent.Render.Post(screen, stack, mouseX, mouseY, partial));
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG] firePostRender failed for {}", screen.getClass().getSimpleName(), t);
        }
    }

    public static void fireInit(Screen screen)
    {
        try
        {
            List<GuiEventListener> listeners = new ArrayList<>(screen.children());
            NeoForge.EVENT_BUS.post(
                new ScreenEvent.Init.Post(screen, listeners, NOOP, NOOP));
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG] fireInit failed for {}", screen.getClass().getSimpleName(), t);
        }
    }

    public static void fireBackgroundDrawn(Screen screen, GuiGraphics stack)
    {
        try
        {
            NeoForge.EVENT_BUS.post(
                new ScreenEvent.BackgroundRendered(screen, stack));
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG] fireBackgroundDrawn failed for {}", screen.getClass().getSimpleName(), t);
        }
    }

    public static boolean fireMouseClicked(Screen screen, double mx, double my, int button)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.MouseButtonPressed.Pre(screen, mx, my, button)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }

    public static boolean fireMouseReleased(Screen screen, double mx, double my, int button)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.MouseButtonReleased.Pre(screen, mx, my, button)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }

    public static boolean fireMouseScroll(Screen screen, double mx, double my, double deltaX, double deltaY)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.MouseScrolled.Pre(screen, mx, my, deltaX, deltaY)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }

    public static boolean fireKeyPressed(Screen screen, int keyCode, int scanCode, int modifiers)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.KeyPressed.Pre(screen, keyCode, scanCode, modifiers)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }

    public static boolean fireKeyReleased(Screen screen, int keyCode, int scanCode, int modifiers)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.KeyReleased.Pre(screen, keyCode, scanCode, modifiers)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }

    public static boolean fireCharTyped(Screen screen, char codePoint, int modifiers)
    {
        try
        {
            return NeoForge.EVENT_BUS.post(
                new ScreenEvent.CharacterTyped.Pre(screen, codePoint, modifiers)).isCanceled();
        }
        catch (Throwable t) { return false; }
    }
}

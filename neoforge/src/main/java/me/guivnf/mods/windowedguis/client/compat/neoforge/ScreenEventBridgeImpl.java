package me.guivnf.mods.windowedguis.client.compat.neoforge;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.function.BooleanSupplier;

public final class ScreenEventBridgeImpl
{
    private ScreenEventBridgeImpl() {}

    public static Screen opening(Screen current, Screen incoming)
    {
        ScreenEvent.Opening event = new ScreenEvent.Opening(current, incoming);
        return NeoForge.EVENT_BUS.post(event).isCanceled() ? null : event.getNewScreen();
    }

    public static void beforeRender(Screen screen, GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial) {}

    public static void closing(Screen screen)
    {
        NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(screen));
    }

    public static boolean mouseClicked(Screen screen, MouseButtonEvent event, boolean doubleClick, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseClickedPre(screen, event, doubleClick)) return true;
        return ClientHooks.onScreenMouseClickedPost(screen, event, doubleClick, action.getAsBoolean());
    }

    public static boolean mouseReleased(Screen screen, MouseButtonEvent event, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseReleasedPre(screen, event)) return true;
        return ClientHooks.onScreenMouseReleasedPost(screen, event, action.getAsBoolean());
    }

    public static boolean mouseDragged(Screen screen, MouseButtonEvent event, double dx, double dy, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseDragPre(screen, event, dx, dy) || action.getAsBoolean()) return true;
        ClientHooks.onScreenMouseDragPost(screen, event, dx, dy);
        return false;
    }

    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        if (NeoForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Pre(screen, mx, my, dx, delta)).isCanceled() || action.getAsBoolean()) return true;
        NeoForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Post(screen, mx, my, dx, delta));
        return false;
    }

    public static boolean keyPressed(Screen screen, KeyEvent event)
    {
        if (ClientHooks.onScreenKeyPressedPre(screen, event) || screen.keyPressed(event)) return true;
        return ClientHooks.onScreenKeyPressedPost(screen, event);
    }

    public static boolean keyReleased(Screen screen, KeyEvent event)
    {
        if (ClientHooks.onScreenKeyReleasedPre(screen, event) || screen.keyReleased(event)) return true;
        return ClientHooks.onScreenKeyReleasedPost(screen, event);
    }

    public static boolean charTyped(Screen screen, CharacterEvent event)
    {
        if (ClientHooks.onScreenCharTypedPre(screen, event) || screen.charTyped(event)) return true;
        ClientHooks.onScreenCharTypedPost(screen, event);
        return false;
    }
}

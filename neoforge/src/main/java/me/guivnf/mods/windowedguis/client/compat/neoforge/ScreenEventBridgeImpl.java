package me.guivnf.mods.windowedguis.client.compat.neoforge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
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

    public static void beforeRender(Screen screen, GuiGraphics gg, int mouseX, int mouseY, float partial) {}

    public static void closing(Screen screen)
    {
        NeoForge.EVENT_BUS.post(new ScreenEvent.Closing(screen));
    }

    public static boolean mouseClicked(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseClickedPre(screen, mx, my, button)) return true;
        return ClientHooks.onScreenMouseClickedPost(screen, mx, my, button, action.getAsBoolean());
    }

    public static boolean mouseReleased(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseReleasedPre(screen, mx, my, button)) return true;
        return ClientHooks.onScreenMouseReleasedPost(screen, mx, my, button, action.getAsBoolean());
    }

    public static boolean mouseDragged(Screen screen, double mx, double my, int button, double dx, double dy, BooleanSupplier action)
    {
        if (ClientHooks.onScreenMouseDragPre(screen, mx, my, button, dx, dy) || action.getAsBoolean()) return true;
        ClientHooks.onScreenMouseDragPost(screen, mx, my, button, dx, dy);
        return false;
    }

    public static boolean mouseScrolled(Screen screen, double mx, double my, double dx, double delta, BooleanSupplier action)
    {
        if (NeoForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Pre(screen, mx, my, dx, delta)).isCanceled() || action.getAsBoolean()) return true;
        NeoForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Post(screen, mx, my, dx, delta));
        return false;
    }

    public static boolean keyPressed(Screen screen, int key, int scancode, int mods)
    {
        if (ClientHooks.onScreenKeyPressedPre(screen, key, scancode, mods) || screen.keyPressed(key, scancode, mods)) return true;
        return ClientHooks.onScreenKeyPressedPost(screen, key, scancode, mods);
    }

    public static boolean keyReleased(Screen screen, int key, int scancode, int mods)
    {
        if (ClientHooks.onScreenKeyReleasedPre(screen, key, scancode, mods) || screen.keyReleased(key, scancode, mods)) return true;
        return ClientHooks.onScreenKeyReleasedPost(screen, key, scancode, mods);
    }

    public static boolean charTyped(Screen screen, char c, int mods)
    {
        if (ClientHooks.onScreenCharTypedPre(screen, c, mods) || screen.charTyped(c, mods)) return true;
        ClientHooks.onScreenCharTypedPost(screen, c, mods);
        return false;
    }
}

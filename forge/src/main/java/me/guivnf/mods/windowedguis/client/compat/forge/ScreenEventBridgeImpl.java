package me.guivnf.mods.windowedguis.client.compat.forge;

import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.function.BooleanSupplier;

public final class ScreenEventBridgeImpl
{
    private ScreenEventBridgeImpl() {}

    public static Screen opening(Screen current, Screen incoming)
    {
        ScreenEvent.Opening event = new ScreenEvent.Opening(current, incoming);
        return MinecraftForge.EVENT_BUS.post(event) ? null : event.getNewScreen();
    }

    public static void closing(Screen screen)
    {
        MinecraftForge.EVENT_BUS.post(new ScreenEvent.Closing(screen));
    }

    public static boolean mouseClicked(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (ForgeHooksClient.onScreenMouseClickedPre(screen, mx, my, button)) return true;
        return ForgeHooksClient.onScreenMouseClickedPost(screen, mx, my, button, action.getAsBoolean());
    }

    public static boolean mouseReleased(Screen screen, double mx, double my, int button, BooleanSupplier action)
    {
        if (ForgeHooksClient.onScreenMouseReleasedPre(screen, mx, my, button)) return true;
        return ForgeHooksClient.onScreenMouseReleasedPost(screen, mx, my, button, action.getAsBoolean());
    }

    public static boolean mouseDragged(Screen screen, double mx, double my, int button, double dx, double dy, BooleanSupplier action)
    {
        if (ForgeHooksClient.onScreenMouseDragPre(screen, mx, my, button, dx, dy) || action.getAsBoolean()) return true;
        ForgeHooksClient.onScreenMouseDragPost(screen, mx, my, button, dx, dy);
        return false;
    }

    public static boolean mouseScrolled(Screen screen, double mx, double my, double delta, BooleanSupplier action)
    {
        if (MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Pre(screen, mx, my, delta)) || action.getAsBoolean()) return true;
        MinecraftForge.EVENT_BUS.post(new ScreenEvent.MouseScrolled.Post(screen, mx, my, delta));
        return false;
    }

    public static boolean keyPressed(Screen screen, int key, int scancode, int mods)
    {
        if (ForgeHooksClient.onScreenKeyPressedPre(screen, key, scancode, mods) || screen.keyPressed(key, scancode, mods)) return true;
        return ForgeHooksClient.onScreenKeyPressedPost(screen, key, scancode, mods);
    }

    public static boolean keyReleased(Screen screen, int key, int scancode, int mods)
    {
        if (ForgeHooksClient.onScreenKeyReleasedPre(screen, key, scancode, mods) || screen.keyReleased(key, scancode, mods)) return true;
        return ForgeHooksClient.onScreenKeyReleasedPost(screen, key, scancode, mods);
    }

    public static boolean charTyped(Screen screen, char c, int mods)
    {
        if (ForgeHooksClient.onScreenCharTypedPre(screen, c, mods) || screen.charTyped(c, mods)) return true;
        ForgeHooksClient.onScreenCharTypedPost(screen, c, mods);
        return false;
    }
}

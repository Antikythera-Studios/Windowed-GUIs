package me.guivnf.mods.windowedguis.client.compat.neoforge;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = WindowedGuisMod.MOD_ID, value = Dist.CLIENT)
public final class WindowedGuisNeoForgeInputHandler
{
    private WindowedGuisNeoForgeInputHandler() {}

    private static java.lang.reflect.Field drawEventMouseX;
    private static java.lang.reflect.Field drawEventMouseY;

    private static int lastRealMouseX;
    private static int lastRealMouseY;

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onScreenDrawPostLate(ScreenEvent.Render.Post e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        try
        {
            ds.renderWindowLayer(e.getGuiGraphics(), lastRealMouseX, lastRealMouseY,
                e.getPartialTick());
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] deferred window layer render failed", t);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenDrawPost(ScreenEvent.Render.Post e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        lastRealMouseX = e.getMouseX();
        lastRealMouseY = e.getMouseY();
        if (!ds.isOverOwnArea(e.getMouseX(), e.getMouseY())) return;
        try
        {
            if (drawEventMouseX == null)
            {
                drawEventMouseX = ScreenEvent.Render.class.getDeclaredField("mouseX");
                drawEventMouseY = ScreenEvent.Render.class.getDeclaredField("mouseY");
                drawEventMouseX.setAccessible(true);
                drawEventMouseY.setAccessible(true);
            }
            drawEventMouseX.setInt(e, -9999);
            drawEventMouseY.setInt(e, -9999);
        }
        catch (ReflectiveOperationException ex)
        {
            WindowedGuisMod.LOGGER.warn(
                "[WG] couldn't park mouseX/Y on Render.Post (JEI tooltip may show through window)", ex);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseClicked(ScreenEvent.MouseButtonPressed.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseClicked(mx, my, e.getButton());
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseReleased(ScreenEvent.MouseButtonReleased.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseReleased(mx, my, e.getButton());
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseScroll(ScreenEvent.MouseScrolled.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseScrolled(mx, my, e.getScrollDeltaX(), e.getScrollDeltaY());
        e.setCanceled(true);
    }
}

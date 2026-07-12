package me.guivnf.mods.windowedguis.client.compat.forge;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WindowedGuisMod.MOD_ID, value = Dist.CLIENT)
public final class WindowedGuisForgeInputHandler
{
    private WindowedGuisForgeInputHandler() {}

    private static java.lang.reflect.Field drawEventMouseX;
    private static java.lang.reflect.Field drawEventMouseY;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenDrawPost(ScreenEvent.DrawScreenEvent.Post e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        if (!ds.isOverOwnArea(e.getMouseX(), e.getMouseY())) return;
        try
        {
            if (drawEventMouseX == null)
            {
                drawEventMouseX = ScreenEvent.DrawScreenEvent.class.getDeclaredField("mouseX");
                drawEventMouseY = ScreenEvent.DrawScreenEvent.class.getDeclaredField("mouseY");
                drawEventMouseX.setAccessible(true);
                drawEventMouseY.setAccessible(true);
            }
            drawEventMouseX.setInt(e, -9999);
            drawEventMouseY.setInt(e, -9999);
        }
        catch (ReflectiveOperationException ex)
        {
            WindowedGuisMod.LOGGER.warn(
                "[WG] couldn't park mouseX/Y on DrawScreenEvent.Post (JEI tooltip may show through window)", ex);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseClicked(ScreenEvent.MouseClickedEvent.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseClicked(mx, my, e.getButton());
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseReleased(ScreenEvent.MouseReleasedEvent.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseReleased(mx, my, e.getButton());
        e.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseScroll(ScreenEvent.MouseScrollEvent.Pre e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
        double mx = e.getMouseX();
        double my = e.getMouseY();
        if (!ds.isOverOwnArea(mx, my)) return;
        ds.mouseScrolled(mx, my, e.getScrollDelta());
        e.setCanceled(true);
    }
}

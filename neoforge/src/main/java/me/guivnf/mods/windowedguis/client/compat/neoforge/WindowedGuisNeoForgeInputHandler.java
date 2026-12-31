package me.guivnf.mods.windowedguis.client.compat.neoforge;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.lang.reflect.Field;

@EventBusSubscriber(modid = WindowedGuisMod.MOD_ID, value = Dist.CLIENT)
public final class WindowedGuisNeoForgeInputHandler
{
    private WindowedGuisNeoForgeInputHandler() {}

    private static Field drawEventMouseX;
    private static Field drawEventMouseY;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onScreenDrawPost(ScreenEvent.Render.Post e)
    {
        if (!(e.getScreen() instanceof DesktopScreen ds)) return;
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
}

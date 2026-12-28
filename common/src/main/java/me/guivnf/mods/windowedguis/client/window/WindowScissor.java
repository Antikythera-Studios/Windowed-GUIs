package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;

public final class WindowScissor
{
    private static boolean active;
    private static double originX;
    private static double originY;
    private static float scale;
    private static int floor;

    private WindowScissor() {}

    static void begin(double x, double y, float windowScale, int visibleBottom)
    {
        Window display = Minecraft.getInstance().getWindow();
        double pixels = display.getGuiScale();
        originX = x * pixels;
        originY = y * pixels;
        scale = windowScale;
        floor = visibleBottom < 0 ? 0 : (int) Math.max(0, Math.floor(display.getHeight() - visibleBottom * pixels));
        active = true;
        release();
    }

    static void end()
    {
        active = false;
        GlStateManager._disableScissorTest();
    }

    public static boolean apply(int x, int y, int width, int height)
    {
        if (!active) return false;
        int screenH = Minecraft.getInstance().getWindow().getHeight();
        int left = (int) Math.floor(originX + x * scale);
        int right = (int) Math.ceil(originX + (x + width) * scale);
        int top = (int) Math.floor(originY + (screenH - y - height) * scale);
        int bottom = (int) Math.ceil(originY + (screenH - y) * scale);
        int lower = Math.max(floor, screenH - bottom);
        GlStateManager._enableScissorTest();
        GlStateManager._scissorBox(left, lower, Math.max(0, right - left), Math.max(0, screenH - top - lower));
        return true;
    }

    public static boolean release()
    {
        if (!active) return false;
        if (floor == 0)
        {
            GlStateManager._disableScissorTest();
            return true;
        }
        Window display = Minecraft.getInstance().getWindow();
        GlStateManager._enableScissorTest();
        GlStateManager._scissorBox(0, floor, display.getWidth(), Math.max(0, display.getHeight() - floor));
        return true;
    }
}

package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;

public final class WindowScissor
{
    private static boolean active;
    private static boolean suspended;
    private static double originX;
    private static double originY;
    private static float scale;
    private static PixelArea limit;

    private WindowScissor() {}

    static void begin(double x, double y, float windowScale, PixelArea visible)
    {
        double pixels = Minecraft.getInstance().getWindow().getGuiScale();
        originX = x * pixels;
        originY = y * pixels;
        scale = windowScale;
        limit = visible;
        active = true;
        release();
    }

    static void suspend()
    {
        active = true;
        suspended = true;
        GlStateManager._disableScissorTest();
    }

    static void end()
    {
        active = false;
        suspended = false;
        GlStateManager._disableScissorTest();
    }

    public static boolean apply(int x, int y, int width, int height)
    {
        if (!active || suspended) return active;
        int screenH = Minecraft.getInstance().getWindow().getHeight();
        int left = (int) Math.floor(originX + x * scale);
        int right = (int) Math.ceil(originX + (x + width) * scale);
        int top = (int) Math.floor(originY + (screenH - y - height) * scale);
        int bottom = (int) Math.ceil(originY + (screenH - y) * scale);
        if (limit != null)
        {
            left = Math.max(left, limit.left());
            right = Math.min(right, limit.right());
            top = Math.max(top, limit.top());
            bottom = Math.min(bottom, limit.bottom());
        }
        clipTo(left, top, right, bottom);
        return true;
    }

    public static boolean release()
    {
        if (!active || suspended) return active;
        if (limit == null) GlStateManager._disableScissorTest();
        else clipTo(limit.left(), limit.top(), limit.right(), limit.bottom());
        return true;
    }

    private static void clipTo(int left, int top, int right, int bottom)
    {
        int screenH = Minecraft.getInstance().getWindow().getHeight();
        GlStateManager._enableScissorTest();
        GlStateManager._scissorBox(left, screenH - bottom, Math.max(0, right - left), Math.max(0, bottom - top));
    }
}

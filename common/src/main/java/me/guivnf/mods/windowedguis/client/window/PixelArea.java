package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;

record PixelArea(int left, int top, int right, int bottom)
{
    static PixelArea of(Area area)
    {
        double pixels = Minecraft.getInstance().getWindow().getGuiScale();
        return new PixelArea((int) (area.x() * pixels), (int) (area.y() * pixels),
            (int) Math.ceil(area.right() * pixels), (int) Math.ceil(area.bottom() * pixels));
    }
}

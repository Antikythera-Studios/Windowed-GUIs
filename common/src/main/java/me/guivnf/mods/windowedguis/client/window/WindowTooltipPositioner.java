package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.screens.Screen;
import me.guivnf.mods.windowedguis.client.draw.WindowTransform;
import me.guivnf.mods.windowedguis.client.draw.TooltipPositioner;
import net.minecraft.util.Mth;
import me.guivnf.mods.windowedguis.client.draw.Point;

public record WindowTooltipPositioner(TooltipPositioner original) implements TooltipPositioner
{
    public static TooltipPositioner wrap(TooltipPositioner positioner)
    {
        return positioner instanceof WindowTooltipPositioner ? positioner : new WindowTooltipPositioner(positioner);
    }

    @Override
    public Point positionTooltip(Screen screen, int mouseX, int mouseY, int width, int height)
    {
        WindowTransform window = WindowTransform.current();
        float scale = window.scale();
        float left = window.left();
        float top = window.top();
        if (scale <= 0f || scale == 1f && left == 0f && top == 0f)
        {
            return original.positionTooltip(screen, mouseX, mouseY, width, height);
        }
        Point onScreen = original.positionTooltip(screen, Math.round(left + mouseX * scale),
            Math.round(top + mouseY * scale), Mth.ceil(width * scale), Mth.ceil(height * scale));
        return new Point(Math.round((onScreen.x() - left) / scale), Math.round((onScreen.y() - top) / scale));
    }
}

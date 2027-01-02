package me.guivnf.mods.windowedguis.client.draw;

import net.minecraft.client.gui.screens.Screen;

public interface TooltipPositioner
{
    TooltipPositioner BESIDE_MOUSE = (screen, mouseX, mouseY, width, height) ->
    {
        int x = mouseX + 12;
        int y = mouseY - 12;
        if (x + width > screen.width) x = Math.max(x - 28 - width, 4);
        if (y + height + 6 > screen.height) y = screen.height - height - 6;
        return new Point(x, y);
    };

    TooltipPositioner ON_SCREEN = (screen, mouseX, mouseY, width, height) ->
        BESIDE_MOUSE.positionTooltip(screen, mouseX, mouseY, width, height);

    Point positionTooltip(Screen screen, int mouseX, int mouseY, int width, int height);
}

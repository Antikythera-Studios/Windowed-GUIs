package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;

enum WindowButton
{
    OPTIONS, CLOSE, MINIMIZE;

    void draw(GuiGraphics gg, int x, int y, int size, boolean lit)
    {
        Sprite.WINDOW_BUTTONS.draw(gg, x, y, size, size, ordinal(), lit ? 1 : 0, Sprite.NO_TINT);
    }
}

package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.GuiGraphicsExtractor;

enum WindowButton
{
    OPTIONS, CLOSE, MINIMIZE;

    void draw(GuiGraphicsExtractor gg, int x, int y, int size, boolean lit)
    {
        Sprite.WINDOW_BUTTONS.draw(gg, x, y, size, size, ordinal(), lit ? 1 : 0, Sprite.NO_TINT);
    }
}

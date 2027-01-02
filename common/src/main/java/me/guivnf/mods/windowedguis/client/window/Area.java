package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.renderer.Rect2i;

public record Area(int x, int y, int width, int height)
{
    public int right() { return x + width; }
    public int bottom() { return y + height; }

    public boolean contains(double mx, double my)
    {
        return mx >= x && mx < right() && my >= y && my < bottom();
    }

    Area grown(int amount)
    {
        return new Area(x - amount, y - amount, width + 2 * amount, height + 2 * amount);
    }

    long overlap(Area other)
    {
        long sharedWidth = Math.min(right(), other.right()) - Math.max(x, other.x);
        long sharedHeight = Math.min(bottom(), other.bottom()) - Math.max(y, other.y);
        return sharedWidth <= 0 || sharedHeight <= 0 ? 0 : sharedWidth * sharedHeight;
    }

    Rect2i toRect()
    {
        return new Rect2i(x, y, width, height);
    }
}

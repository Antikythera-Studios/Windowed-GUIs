package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

record ClipArea(int left, int top, int right, int bottom)
{
    static ClipArea of(Area area)
    {
        return new ClipArea(area.x(), area.y(), area.right(), area.bottom());
    }

    void during(GuiGraphicsExtractor gg, Runnable drawing)
    {
        if (left >= right || top >= bottom) return;
        gg.enableScissor(left, top, right, bottom);
        try
        {
            drawing.run();
        }
        finally
        {
            gg.disableScissor();
        }
    }

    List<ClipArea> without(List<ClipArea> holes)
    {
        List<ClipArea> parts = List.of(this);
        for (ClipArea hole : holes)
        {
            List<ClipArea> remaining = new ArrayList<>();
            for (ClipArea part : parts) part.cutOut(hole, remaining);
            parts = remaining;
        }
        return parts;
    }

    private void cutOut(ClipArea hole, List<ClipArea> parts)
    {
        int holeLeft = Math.max(left, hole.left);
        int holeTop = Math.max(top, hole.top);
        int holeRight = Math.min(right, hole.right);
        int holeBottom = Math.min(bottom, hole.bottom);
        if (holeLeft >= holeRight || holeTop >= holeBottom)
        {
            parts.add(this);
            return;
        }
        if (top < holeTop) parts.add(new ClipArea(left, top, right, holeTop));
        if (left < holeLeft) parts.add(new ClipArea(left, holeTop, holeLeft, holeBottom));
        if (holeRight < right) parts.add(new ClipArea(holeRight, holeTop, right, holeBottom));
        if (holeBottom < bottom) parts.add(new ClipArea(left, holeBottom, right, bottom));
    }
}

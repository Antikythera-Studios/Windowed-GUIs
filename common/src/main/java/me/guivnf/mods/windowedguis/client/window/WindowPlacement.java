package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

final class WindowPlacement
{
    private static final int GAP = 4;

    private WindowPlacement() {}

    static Spot findSpot(Window window, List<Window> others)
    {
        Minecraft mc = Minecraft.getInstance();
        List<Area> taken = others.stream()
            .filter(other -> other != window && other.isPlaced() && !other.isMinimized())
            .map(other -> Area.of(other, other.x(), other.y())).toList();
        int maxX = Math.max(0, mc.getWindow().getGuiScaledWidth() - window.outerWidth());
        int maxY = mc.getWindow().getGuiScaledHeight() - window.outerHeight();
        int minY = Taskbar.visibleHeight() + window.chromeRise();
        Spot middle = new Spot(maxX / 2, Math.max(minY, maxY / 2));

        List<Integer> columns = new ArrayList<>(List.of(middle.x(), 0, maxX));
        List<Integer> rows = new ArrayList<>(List.of(middle.y(), minY, Math.max(minY, maxY)));
        for (Area area : taken)
        {
            columns.add(area.right() + GAP);
            columns.add(area.left() - GAP - window.outerWidth());
            rows.add(area.bottom() + GAP + window.chromeRise());
            rows.add(area.top() - GAP - window.outerHeight());
        }

        Spot best = middle;
        long bestCost = Long.MAX_VALUE;
        for (int x : columns)
        {
            for (int y : rows)
            {
                if (x < 0 || x > maxX || y < minY || y > Math.max(minY, maxY)) continue;
                Area area = Area.of(window, x, y);
                long covered = taken.stream().mapToLong(area::overlap).sum();
                long cost = covered * maxDistance(mc) + Math.abs(x - middle.x()) + Math.abs(y - middle.y());
                if (cost >= bestCost) continue;
                bestCost = cost;
                best = new Spot(x, y);
            }
        }
        return best;
    }

    private static long maxDistance(Minecraft mc)
    {
        return mc.getWindow().getGuiScaledWidth() + mc.getWindow().getGuiScaledHeight();
    }

    record Spot(int x, int y) {}

    private record Area(int left, int top, int right, int bottom)
    {
        static Area of(Window window, int x, int y)
        {
            return new Area(x, y - window.chromeRise(), x + window.outerWidth(), y + window.outerHeight());
        }

        long overlap(Area other)
        {
            long width = Math.min(right, other.right) - Math.max(left, other.left);
            long height = Math.min(bottom, other.bottom) - Math.max(top, other.top);
            return width <= 0 || height <= 0 ? 0 : width * height;
        }
    }
}

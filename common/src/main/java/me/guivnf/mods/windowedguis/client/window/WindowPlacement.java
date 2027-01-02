package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.ItemLists;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

final class WindowPlacement
{
    static final int GAP = 4;
    private static final int COVERED_WINDOW = 4;

    private WindowPlacement() {}

    record Spot(int x, int y) {}

    private record Row(List<Window> windows, int width, int height) {}

    static Spot findSpot(Window window, List<Window> others)
    {
        List<Area> taken = others.stream()
            .filter(other -> other != window && other.isPlaced() && !other.isMinimized())
            .flatMap(other -> Stream.of(other.reachedArea(), TrashDock.area(other))).filter(Objects::nonNull).toList();
        Area space = Taskbar.workArea();
        int left = window.leftReach();
        int width = window.outerWidth();
        int height = window.outerHeight();
        int rise = window.topRise();
        int minX = Math.min(space.x() + left, Math.max(space.x(), space.right() - width));
        int maxX = Math.max(minX, space.right() - width);
        int minY = space.y() + rise;
        int maxY = Math.max(minY, space.bottom() - height);
        Spot middle = new Spot((minX + maxX) / 2, Math.max(minY, space.y() + (space.height() - height) / 2));

        List<Area> lists = ItemLists.areas();
        List<Integer> columns = new ArrayList<>(List.of(middle.x(), minX, maxX));
        List<Integer> rows = new ArrayList<>(List.of(middle.y(), minY, maxY));
        for (Area area : Stream.concat(taken.stream(), lists.stream()).toList())
        {
            columns.add(area.right() + GAP + left);
            columns.add(area.x() - GAP - width);
            rows.add(area.bottom() + GAP + rise);
            rows.add(area.y() - GAP - height);
        }

        Spot best = middle;
        long bestCost = Long.MAX_VALUE;
        for (int x : columns)
        {
            for (int y : rows)
            {
                if (x < minX || x > maxX || y < minY || y > maxY) continue;
                Area area = new Area(x - left, y - rise, left + width, height + rise);
                long covered = taken.stream().mapToLong(area::overlap).sum();
                long hidden = covered * COVERED_WINDOW + lists.stream().mapToLong(area::overlap).sum();
                long cost = hidden * (space.width() + space.height()) + Math.abs(x - middle.x()) + Math.abs(y - middle.y());
                if (cost >= bestCost) continue;
                bestCost = cost;
                best = new Spot(x, y);
            }
        }
        return best;
    }

    static void tidy(List<Window> windows)
    {
        List<Window> movable = windows.stream().filter(window -> !window.isPinned() && !window.isMinimized())
            .sorted(Comparator.comparingInt((Window window) -> window.y() / 64).thenComparingInt(Window::x)).toList();
        if (windows.stream().anyMatch(Window::isPinned)) tidyAround(movable, windows);
        else tidyInRows(movable);
    }

    private static void tidyAround(List<Window> movable, List<Window> all)
    {
        List<Window> placed = new ArrayList<>(all);
        placed.removeAll(movable);
        for (Window window : movable)
        {
            Spot spot = findSpot(window, placed);
            window.moveTo(spot.x(), spot.y());
            placed.add(window);
        }
    }

    private static void tidyInRows(List<Window> windows)
    {
        Area space = ItemLists.uncovered(Taskbar.workArea());
        List<Row> rows = rows(windows, space.width());
        if (heightOf(rows) > space.height() || rows.stream().anyMatch(row -> row.width() > space.width()))
        {
            arrange(rows(windows, Taskbar.workArea().width()), Taskbar.workArea());
        }
        else arrange(rows, space);
    }

    private static int heightOf(List<Row> rows)
    {
        return rows.stream().mapToInt(Row::height).sum() + GAP * (rows.size() - 1);
    }

    private static void arrange(List<Row> rows, Area space)
    {
        int total = heightOf(rows);
        int overflow = Math.max(0, total - space.height());
        int pull = rows.size() < 2 ? 0 : (overflow + rows.size() - 2) / (rows.size() - 1);
        int y = space.y() + Math.max(0, (space.height() - total) / 2);
        for (Row row : rows)
        {
            int x = space.x() + Math.max(0, (space.width() - row.width()) / 2);
            for (Window window : row.windows())
            {
                window.moveTo(x + window.leftReach(), y + window.topRise());
                x += window.leftReach() + window.outerWidth() + GAP;
            }
            y += Math.max(0, row.height() + GAP - pull);
        }
        if (pull > 0) rows.forEach(row -> row.windows().forEach(WindowManager::focusOrRestore));
    }

    private static List<Row> rows(List<Window> windows, int space)
    {
        List<Row> rows = new ArrayList<>();
        List<Window> current = new ArrayList<>();
        int width = 0;
        int height = 0;
        for (Window window : windows)
        {
            int needed = window.leftReach() + window.outerWidth();
            if (!current.isEmpty() && width + GAP + needed > space)
            {
                rows.add(new Row(current, width, height));
                current = new ArrayList<>();
                width = 0;
                height = 0;
            }
            width += needed + (current.isEmpty() ? 0 : GAP);
            height = Math.max(height, window.topRise() + window.outerHeight());
            current.add(window);
        }
        if (!current.isEmpty()) rows.add(new Row(current, width, height));
        return rows;
    }
}

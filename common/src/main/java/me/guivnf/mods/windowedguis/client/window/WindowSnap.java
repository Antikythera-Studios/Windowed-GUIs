package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

final class WindowSnap
{
    private static final int REACH = 5;

    private record Line(int position, int guide, Area with) {}

    private static List<Area> guides = List.of();

    private WindowSnap() {}

    static WindowPlacement.Spot snap(Window moving, int x, int y, List<Window> others)
    {
        Area space = Taskbar.workArea();
        int width = moving.outerWidth();
        int height = moving.outerHeight();
        int rise = moving.topRise();
        List<Line> columns = new ArrayList<>();
        List<Line> rows = new ArrayList<>();
        columns.add(new Line(space.x(), space.x(), space));
        columns.add(new Line(space.right() - width, space.right() - 1, space));
        columns.add(new Line(space.x() + (space.width() - width) / 2, space.x() + space.width() / 2, space));
        rows.add(new Line(space.y() + rise, space.y(), space));
        rows.add(new Line(space.bottom() - height, space.bottom() - 1, space));
        for (Window other : others)
        {
            if (other == moving || !other.isPlaced() || other.isMinimized()) continue;
            Area frame = other.outerArea();
            int top = other.y();
            columns.add(new Line(frame.x(), frame.x(), frame));
            if (Math.abs(frame.x() - x) > REACH) columns.add(new Line(frame.right() - width, frame.right() - 1, frame));
            rows.add(new Line(top, top, frame));
            if (Math.abs(top - y) > REACH) rows.add(new Line(frame.bottom() - height, frame.bottom() - 1, frame));
            if (y - rise < frame.bottom() && y + height > frame.y())
            {
                columns.add(new Line(frame.right() + WindowPlacement.GAP, frame.right() + WindowPlacement.GAP / 2, frame));
                columns.add(new Line(frame.x() - WindowPlacement.GAP - width, frame.x() - WindowPlacement.GAP / 2, frame));
            }
            if (x < frame.right() && x + width > frame.x())
            {
                rows.add(new Line(frame.bottom() + WindowPlacement.GAP + rise, frame.bottom() + WindowPlacement.GAP / 2, frame));
                rows.add(new Line(frame.y() - WindowPlacement.GAP - height, frame.y() - WindowPlacement.GAP / 2, frame));
            }
        }

        Line column = nearest(columns, x);
        Line row = nearest(rows, y);
        WindowPlacement.Spot spot = new WindowPlacement.Spot(column == null ? x : column.position(), row == null ? y : row.position());
        Area placed = new Area(spot.x(), spot.y() - rise, width, height + rise);
        guides = new ArrayList<>();
        if (column != null)
        {
            int from = Math.min(placed.y(), column.with().y());
            guides.add(new Area(column.guide(), from, 1, Math.max(placed.bottom(), column.with().bottom()) - from));
        }
        if (row != null)
        {
            int from = Math.min(placed.x(), row.with().x());
            guides.add(new Area(from, row.guide(), Math.max(placed.right(), row.with().right()) - from, 1));
        }
        return spot;
    }

    private static Line nearest(List<Line> lines, int position)
    {
        Line best = null;
        for (Line line : lines)
        {
            int distance = Math.abs(line.position() - position);
            if (distance <= REACH && (best == null || distance < Math.abs(best.position() - position))) best = line;
        }
        return best;
    }

    static void clear()
    {
        guides = List.of();
    }

    static void render(GuiGraphicsExtractor gg)
    {
        for (Area guide : guides) Sprite.GUIDE.draw(gg, guide);
    }
}

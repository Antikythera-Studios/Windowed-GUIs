package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

record RaisedTabs(int left, int top, int right, int bottom, int distance)
{
    private static final int OVERLAP = 4;
    private static final int LOOSE_GAP = 8;
    private static final int GAP = 2;
    private static final int MARGIN = 2;
    private static final int SLOT_SIZE = 18;

    boolean showsAt(double x, double y)
    {
        return covers(x, y + distance);
    }

    boolean covers(double x, double y)
    {
        return x >= left && x < right && y >= top && y < bottom;
    }

    static List<RaisedTabs> find(AbstractContainerScreen<?> screen, InventoryCrop crop, int width)
    {
        List<Rect2i> onLeft = new ArrayList<>();
        List<Rect2i> onRight = new ArrayList<>();
        for (Rect2i part : partsOf(screen, crop))
        {
            if (part.getX() + part.getWidth() <= OVERLAP) onLeft.add(part);
            else if (part.getX() >= width - OVERLAP) onRight.add(part);
        }
        List<RaisedTabs> raised = new ArrayList<>();
        raise(onLeft, crop, raised);
        raise(onRight, crop, raised);
        return raised;
    }

    static List<SideArea> findUnmoved(AbstractContainerScreen<?> screen, InventoryCrop crop, List<RaisedTabs> raised)
    {
        int start = crop.frame().start();
        int end = crop.frame().end();
        int leftBottom = raised.stream().filter(tabs -> tabs.left < start).mapToInt(RaisedTabs::top).findFirst().orElse(InventoryCrop.FAR_OUT);
        int rightBottom = raised.stream().filter(tabs -> tabs.left >= start).mapToInt(RaisedTabs::top).findFirst().orElse(InventoryCrop.FAR_OUT);
        boolean left = crop.showsLeft();
        boolean right = crop.showsRight();
        for (Rect2i part : partsOf(screen, crop))
        {
            left |= part.getX() < start && part.getY() < leftBottom;
            right |= part.getX() + part.getWidth() > end && part.getY() < rightBottom;
        }
        List<SideArea> areas = new ArrayList<>();
        if (left) addAreas(areas, crop, -InventoryCrop.FAR_OUT, start, leftBottom);
        if (right) addAreas(areas, crop, end, InventoryCrop.FAR_OUT, rightBottom);
        return areas;
    }

    private static void addAreas(List<SideArea> areas, InventoryCrop crop, int left, int right, int bottom)
    {
        int top = crop.cut();
        List<AbstractWidget> hidden = crop.besideInventory().stream()
            .filter(widget -> widget.getX() < right && widget.getX() + widget.getWidth() > left)
            .sorted(Comparator.comparingInt(AbstractWidget::getY)).toList();
        for (AbstractWidget widget : hidden)
        {
            if (widget.getY() > top) areas.add(new SideArea(left, top, right, Math.min(bottom, widget.getY())));
            top = Math.max(top, widget.getY() + widget.getHeight());
        }
        if (top < bottom) areas.add(new SideArea(left, top, right, bottom));
    }

    private static List<Rect2i> partsOf(AbstractContainerScreen<?> screen, InventoryCrop crop)
    {
        AbstractContainerScreenAccessor access = (AbstractContainerScreenAccessor) screen;
        int left = access.windowedguis$getLeftPos();
        int top = access.windowedguis$getTopPos();
        List<Rect2i> parts = new ArrayList<>();
        for (GuiEventListener child : screen.children())
        {
            if (child instanceof AbstractWidget widget && widget.visible && widget.getWidth() > 0 && !crop.besideInventory().contains(widget))
            {
                parts.add(new Rect2i(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        for (Slot slot : screen.getMenu().slots)
        {
            if (slot.isActive() && !crop.hidden().contains(slot)) parts.add(new Rect2i(left + slot.x - 1, top + slot.y - 1, SLOT_SIZE, SLOT_SIZE));
        }
        return parts;
    }

    private static void raise(List<Rect2i> tabs, InventoryCrop crop, List<RaisedTabs> raised)
    {
        tabs.sort(Comparator.comparingInt(Rect2i::getY));
        int end = 0;
        for (int i = 0; i < tabs.size(); i++)
        {
            int y = tabs.get(i).getY();
            int tabEnd = y + tabs.get(i).getHeight();
            int distance = y - Math.max(end == 0 ? 0 : end + GAP, y - crop.removed());
            if (tabEnd > crop.height() && distance > LOOSE_GAP)
            {
                raised.add(around(tabs.subList(i, tabs.size()), distance));
                return;
            }
            end = Math.max(end, tabEnd);
        }
    }

    private static RaisedTabs around(List<Rect2i> tabs, int distance)
    {
        int left = tabs.stream().mapToInt(Rect2i::getX).min().orElseThrow();
        int right = tabs.stream().mapToInt(tab -> tab.getX() + tab.getWidth()).max().orElseThrow();
        int bottom = tabs.stream().mapToInt(tab -> tab.getY() + tab.getHeight()).max().orElseThrow();
        return new RaisedTabs(left, tabs.get(0).getY(), right, bottom + MARGIN, distance);
    }
}

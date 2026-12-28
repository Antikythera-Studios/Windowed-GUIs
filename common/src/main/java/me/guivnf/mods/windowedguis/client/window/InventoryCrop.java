package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.client.window.BackgroundImage.Span;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

record InventoryCrop(int cut, int resume, int frameHeight, Span frame, int split, int leftShift, int rightShift,
                     List<Rect2i> labelAreas, List<Slot> hidden, List<AbstractWidget> besideInventory,
                     boolean showsLeft, boolean showsRight, boolean drawnWhole, boolean seeThrough)
{
    static final int FAR_OUT = 10000;
    private static final int COLUMNS = 9;
    private static final int SLOT_REACH = 17;
    private static final int LABEL_HEIGHT = 12;
    private static final int SNUG_GAP = 5;
    private static final double SAME_ROW = 6.0;

    static InventoryCrop at(int cut, int resume, int frameHeight, Span frame, int split, int leftShift, int rightShift)
    {
        return new InventoryCrop(cut, resume, frameHeight, frame, split, leftShift, rightShift,
            List.of(), List.of(), List.of(), false, false, false, false);
    }

    int height()
    {
        return cut + frameHeight - resume;
    }

    int removed()
    {
        return resume - cut;
    }

    boolean hasOwnEdge()
    {
        return resume < frameHeight;
    }

    boolean coversLabel(double x, double y)
    {
        return labelAreas.stream().anyMatch(area -> x >= area.getX() && x < area.getX() + area.getWidth()
            && y >= area.getY() && y < area.getY() + area.getHeight());
    }

    boolean spansColumn(double x, int width)
    {
        return x >= Math.min(0, frame.start()) && x < Math.max(width, frame.end());
    }

    boolean hidesControlAt(double x, double y)
    {
        return besideInventory.stream().anyMatch(widget -> widget.isMouseOver(x, y));
    }

    boolean isOverlaid(AbstractContainerScreen<?> screen)
    {
        AbstractContainerScreenAccessor access = (AbstractContainerScreenAccessor) screen;
        int left = access.windowedguis$getLeftPos();
        int top = access.windowedguis$getTopPos();
        return hidden.stream().limit(COLUMNS).anyMatch(slot ->
        {
            double x = left + slot.x + SLOT_REACH / 2.0;
            return reachesOverCut(screen.getChildAt(x, cut + 1).orElse(null))
                || slot.isActive() && access.windowedguis$findSlot(x, top + slot.y + SLOT_REACH / 2.0) == null;
        });
    }

    private boolean reachesOverCut(GuiEventListener listener)
    {
        return listener instanceof AbstractWidget widget && widget.visible && widget.getY() < cut - LABEL_HEIGHT;
    }

    boolean cutsThrough(Rect2i control)
    {
        return control.getY() < cut && control.getY() + control.getHeight() > cut;
    }

    InventoryCrop around(BackgroundImage image, List<Slot> inventory, int labelTop, int left, int right,
                         List<Rect2i> controls, List<Rect2i> hiddenControls, List<AbstractWidget> besideInventory, boolean drawnWhole)
    {
        List<Rect2i> areas = new ArrayList<>(hiddenControls.stream().filter(this::cutsThrough).toList());
        int start = left;
        int top = freeFrom(left, labelTop, controls);
        for (int x = left + 1; x <= right; x++)
        {
            int next = x == right ? -1 : freeFrom(x, labelTop, controls);
            if (next == top) continue;
            if (top < cut) areas.add(new Rect2i(start, top, x - start, cut - top));
            start = x;
            top = next;
        }
        return new InventoryCrop(cut, resume, frameHeight, frame, split, leftShift, rightShift,
            List.copyOf(areas), inventory, besideInventory,
            image.hasContent(-FAR_OUT, frame.start(), cut), image.hasContent(frame.end(), FAR_OUT, cut), drawnWhole,
            image.isSeeThrough(left, right, labelTop, cut));
    }

    private static int freeFrom(int x, int labelTop, List<Rect2i> controls)
    {
        return controls.stream().filter(control -> x >= control.getX() && x < control.getX() + control.getWidth())
            .mapToInt(control -> control.getY() + control.getHeight()).reduce(labelTop, Math::max);
    }

    boolean endsEvenly(BackgroundImage image, int left, int right)
    {
        Span above = image.frameAt(cut - 1, left, right);
        Span below = image.frameAt(resume, left, right);
        return above != null && (below == null || image.difference(cut - 1, above, resume, below) <= SAME_ROW);
    }

    InventoryCrop levelWith(int neighbourEnd, int last)
    {
        int lower = neighbourEnd - height();
        if (lower <= 0 || lower > SNUG_GAP || cut + lower > last) return this;
        return new InventoryCrop(cut + lower, resume, frameHeight, frame, split, leftShift, rightShift,
            labelAreas, hidden, besideInventory, showsLeft, showsRight, drawnWhole, seeThrough);
    }
}

package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.client.window.BackgroundImage.Span;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class InventoryCropFinder
{
    private static final int COLUMNS = 9;
    private static final int ROWS = 3;
    private static final int SLOT_SPACING = 18;
    private static final int SLOT_REACH = 17;
    private static final int SLOT_GAP = 2;
    private static final int MIN_HOTBAR_DROP = 54;
    private static final int MAX_HOTBAR_DROP = 64;
    private static final int FRAME_MARGIN = 7;
    private static final int LABEL_HEIGHT = 12;
    private static final int LABEL_SEARCH = 16;
    private static final int MAX_STEP = 6;
    private static final int SNUG_GAP = 5;
    private static final double STEP_COST = 0.5;
    private static final double SAME_ROW = 6.0;

    private final AbstractContainerScreen<?> screen;
    private final AbstractContainerScreenAccessor access;
    private final int width;
    private final int height;
    private final int leftPos;
    private final int topPos;
    private final List<Slot> shown;
    private final List<Slot> inventory;
    private final List<Rect2i> controls = new ArrayList<>();
    private final List<Rect2i> hiddenControls = new ArrayList<>();
    private final List<AbstractWidget> besideInventory = new ArrayList<>();
    private BackgroundImage background;
    private BackgroundImage whole;
    private BackgroundImage image;
    private boolean drawnWhole;
    private int top;
    private int bottom;
    private int left;
    private int right;
    private int labelTop;
    private int content;

    private InventoryCropFinder(AbstractContainerScreen<?> screen, int width, int height)
    {
        this.screen = screen;
        this.access = (AbstractContainerScreenAccessor) screen;
        this.width = width;
        this.height = height;
        this.leftPos = access.windowedguis$getLeftPos();
        this.topPos = access.windowedguis$getTopPos();
        this.shown = screen.getMenu().slots.stream().filter(this::isShown).toList();
        this.inventory = inventorySlots(shown);
    }

    static InventoryCrop find(AbstractContainerScreen<?> screen, int width, int height, Consumer<GuiGraphicsExtractor> wholeScreen)
    {
        InventoryCropFinder finder = new InventoryCropFinder(screen, width, height);
        if (finder.inventory.isEmpty()) return null;
        finder.measureInventory();
        if (finder.bottom >= height || !finder.readImages(wholeScreen)) return null;
        return finder.sortSlots() && finder.sortWidgets() && finder.findLabel() ? finder.crop() : null;
    }

    private boolean isShown(Slot slot)
    {
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        return slot.isActive() && x > -SLOT_SPACING && x < width && y >= 0 && y < height;
    }

    private void measureInventory()
    {
        top = topPos + inventory.stream().mapToInt(slot -> slot.y).min().orElseThrow() - 1;
        bottom = topPos + inventory.stream().mapToInt(slot -> slot.y).max().orElseThrow() + SLOT_REACH;
        left = leftPos + inventory.stream().mapToInt(slot -> slot.x).min().orElseThrow() - 1;
        right = leftPos + inventory.stream().mapToInt(slot -> slot.x).max().orElseThrow() + SLOT_REACH;
        labelTop = labelTop(topPos + access.windowedguis$getInventoryLabelY(), top);
    }

    private boolean readImages(Consumer<GuiGraphicsExtractor> wholeScreen)
    {
        boolean wider = left < FRAME_MARGIN || right > width - FRAME_MARGIN;
        background = BackgroundImage.capture(screen, width, height, wider,
            gg -> screen.extractBackground(gg, -InventoryCrop.FAR_OUT, -InventoryCrop.FAR_OUT, 0f));
        whole = BackgroundImage.capture(screen, width, height, wider, wholeScreen);
        if (background == null || whole == null) return false;
        drawnWhole = background.frameAt(bottom, left, right) == null && whole.frameAt(bottom, left, right) != null;
        image = drawnWhole ? whole : background;
        return true;
    }

    private boolean sortSlots()
    {
        for (Slot slot : shown)
        {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            if (inventory.contains(slot) || !image.isAttached(x, y, SLOT_REACH, SLOT_REACH, left, right)) continue;
            if (y + SLOT_REACH > top) return false;
            keepAbove(new Rect2i(x - 1, y - 1, SLOT_SPACING, SLOT_SPACING));
        }
        return true;
    }

    private boolean sortWidgets()
    {
        for (GuiEventListener child : screen.children())
        {
            if (!(child instanceof AbstractWidget widget) || !widget.visible) continue;
            Rect2i area = new Rect2i(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight());
            if (hugsInventory(area)) besideInventory.add(widget);
            else if (image.isAttached(area.getX(), area.getY(), area.getWidth(), area.getHeight(), left, right) && !sort(area)) return false;
        }
        return true;
    }

    private boolean hugsInventory(Rect2i area)
    {
        int gap = Math.max(left - area.getX() - area.getWidth(), area.getX() - right);
        return gap >= -1 && gap <= SLOT_GAP && area.getHeight() <= SLOT_SPACING
            && area.getY() >= labelTop && area.getY() + area.getHeight() <= bottom;
    }

    private boolean sort(Rect2i area)
    {
        int x = area.getX();
        int y = area.getY();
        int areaBottom = y + area.getHeight();
        boolean beside = x + area.getWidth() <= left || x >= right;
        if (areaBottom > top && y < bottom && beside && x >= 0 && x + area.getWidth() <= width) return false;
        if (y < labelTop && areaBottom > top) return false;
        boolean overLabel = (y + areaBottom) / 2 >= labelTop && (y >= top || area.getHeight() <= LABEL_HEIGHT);
        if (overLabel) hiddenControls.add(area);
        else keepAbove(area);
        return true;
    }

    private void keepAbove(Rect2i area)
    {
        content = Math.max(content, area.getY() + area.getHeight());
        controls.add(area);
    }

    private boolean findLabel()
    {
        Minecraft mc = Minecraft.getInstance();
        int labelWidth = mc.font.width(mc.player.getInventory().getDisplayName());
        if (drawnWhole) return image.isBlankBetween(labelTop, top, left + labelWidth + SLOT_GAP, right, bottom);
        Rect2i text = whole.areaDrawnOver(background, content, labelTop);
        boolean isLabel = Math.abs(text.getX() - left) <= FRAME_MARGIN && Math.abs(text.getWidth() - labelWidth) <= SLOT_GAP;
        if (isLabel) labelTop = text.getY() - 1;
        if (labelTop > 0) whole.partsAcross(background, labelTop, top).forEach(this::keepAbove);
        return true;
    }

    private InventoryCrop crop()
    {
        InventoryCrop crop = seam(image, width, height, content, Math.max(labelTop, Math.min(content, top)),
            drawnWhole ? labelTop : top, bottom, left, right);
        if (crop == null || drawnWhole && (crop.cut() > labelTop || !crop.endsEvenly(whole, left, right))) return null;
        return crop.around(image, inventory, labelTop, left, right, controls, hiddenControls, besideInventory, drawnWhole);
    }

    private static int labelTop(int labelY, int inventoryTop)
    {
        boolean aboveInventory = labelY >= inventoryTop - LABEL_SEARCH && labelY < inventoryTop;
        return aboveInventory ? labelY - 1 : inventoryTop - LABEL_HEIGHT;
    }

    private static InventoryCrop seam(BackgroundImage image, int width, int height, int content, int labelTop,
                                      int top, int bottom, int left, int right)
    {
        for (int row = Math.max(1, content); row <= top; row++)
        {
            if (image.frameAt(row, left, right) == null && (content > 0 || image.frameAt(row - 1, left, right) != null))
            {
                return InventoryCrop.at(row, height, height, frameBelow(image, row, height, left, right), width, 0, 0);
            }
        }

        int blank = blankTop(image, content, labelTop, top, bottom, left, right);
        int last = evenRowsEnd(image, Math.max(1, blank), top, left, right);
        int wanted = last < labelTop || labelTop - blank <= SNUG_GAP ? blank : labelTop;
        InventoryCrop best = null;
        double bestCost = Double.MAX_VALUE;
        for (int cut = Math.max(1, blank); cut <= last; cut++)
        {
            Span above = image.frameAt(cut - 1, left, right);
            Span at = image.frameAt(cut, left, right);
            if (above == null || at == null) continue;
            for (int resume = bottom; resume < height; resume++)
            {
                Span below = image.frameAt(resume, left, right);
                if (below == null) break;
                double match = Math.min(image.difference(cut - 1, above, resume, below), image.difference(cut, at, resume, below));
                double cost = match + STEP_COST * (Math.abs(cut - wanted) + resume - bottom);
                if (cost >= bestCost) continue;
                bestCost = cost;
                int split = Math.max(0, (Math.max(above.start(), below.start()) + Math.min(above.end(), below.end())) / 2);
                best = InventoryCrop.at(cut, resume, height, frameBelow(image, cut - 1, height, left, right), split,
                    above.start() - below.start(), above.end() - below.end());
            }
        }
        return best == null ? null : best.levelWith(image.neighbourEnd(best.cut()), last);
    }

    private static Span frameBelow(BackgroundImage image, int from, int height, int left, int right)
    {
        int start = left;
        int end = right;
        for (int row = from; row < height; row++)
        {
            Span span = image.frameAt(row, left, right);
            if (span == null) continue;
            start = Math.min(start, span.start());
            end = Math.max(end, span.end());
        }
        return new Span(start, end);
    }

    private static int blankTop(BackgroundImage image, int content, int labelTop, int top, int bottom, int left, int right)
    {
        Span reference = image.coveredBy(bottom, left, right);
        if (reference == null) return labelTop;
        int row = top;
        while (row > content && !isBlank(image, row - 1, bottom, reference)) row--;
        if (row <= content) return labelTop;
        while (true)
        {
            while (row > content && isBlank(image, row - 1, bottom, reference)) row--;
            int above = row - 1;
            while (above > content && row - above < MAX_STEP && !isBlank(image, above, bottom, reference)) above--;
            boolean wideningStep = above > content && isBlank(image, above, bottom, reference)
                && !image.frameAt(above, left, right).equals(image.frameAt(row, left, right));
            if (!wideningStep) return row;
            row = above;
        }
    }

    private static int evenRowsEnd(BackgroundImage image, int from, int top, int left, int right)
    {
        Span first = image.frameAt(from, left, right);
        if (first == null) return top;
        int row = from + 1;
        while (row <= top)
        {
            Span span = image.frameAt(row, left, right);
            if (!first.equals(span) || image.difference(row, span, from, first) > SAME_ROW) break;
            row++;
        }
        return row - 1;
    }

    private static boolean isBlank(BackgroundImage image, int row, int blankRow, Span columns)
    {
        return image.coveredBy(row, columns.start(), columns.end()) != null
            && image.difference(row, columns, blankRow, columns) <= SAME_ROW;
    }

    private static List<Slot> inventorySlots(List<Slot> slots)
    {
        List<Slot> own = slots.stream().filter(slot -> slot.container instanceof Inventory inventory
            && slot.getContainerSlot() < inventory.getNonEquipmentItems().size()).toList();
        if (own.size() >= COLUMNS * ROWS) return own;
        for (int first = slots.size() - COLUMNS * (ROWS + 1); first >= 0; first--)
        {
            List<Slot> candidate = slots.subList(first, first + COLUMNS * (ROWS + 1));
            if (isInventoryGrid(candidate, 0, COLUMNS * ROWS) || isInventoryGrid(candidate, COLUMNS, 0)) return candidate;
        }
        return List.of();
    }

    private static boolean isInventoryGrid(List<Slot> slots, int main, int hotbar)
    {
        Slot corner = slots.get(main);
        int drop = slots.get(hotbar).y - corner.y;
        if (drop < MIN_HOTBAR_DROP || drop > MAX_HOTBAR_DROP) return false;
        for (int i = 0; i < COLUMNS * ROWS; i++)
        {
            Slot slot = slots.get(main + i);
            if (slot.x != corner.x + i % COLUMNS * SLOT_SPACING || slot.y != corner.y + i / COLUMNS * SLOT_SPACING) return false;
        }
        for (int i = 0; i < COLUMNS; i++)
        {
            Slot slot = slots.get(hotbar + i);
            if (slot.x != corner.x + i * SLOT_SPACING || slot.y != corner.y + drop) return false;
        }
        return true;
    }
}

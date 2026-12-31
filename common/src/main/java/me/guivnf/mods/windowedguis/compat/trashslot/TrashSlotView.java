package me.guivnf.mods.windowedguis.compat.trashslot;

import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;

import java.util.function.BooleanSupplier;

public final class TrashSlotView
{
    private static final int SPACE = 64;
    private static final int LOOSE_SIZE = 28;
    private static final int HIGHLIGHT_SIZE = 24;
    private static final Identifier HIGHLIGHT_BACK = Identifier.withDefaultNamespace("container/slot_highlight_back");
    private static final Identifier HIGHLIGHT_FRONT = Identifier.withDefaultNamespace("container/slot_highlight_front");

    public final AbstractContainerScreen<?> screen;
    private final Object component;
    private final Object ownSettings;

    TrashSlotView(AbstractContainerScreen<?> screen, Object component, Object ownSettings)
    {
        this.screen = screen;
        this.component = component;
        this.ownSettings = ownSettings;
    }

    public boolean isWanted()
    {
        return TrashSlotCompat.isEnabled(ownSettings);
    }

    public int[] ownPosition()
    {
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) screen;
        int[] slot = TrashSlotCompat.position(ownSettings);
        int right = frame.windowedguis$getImageWidth() - 24;
        int bottom = frame.windowedguis$getImageHeight() - 1;
        if (slot[1] < bottom) return new int[]{slot[0] - 6, slot[1] - 6};
        return new int[]{slot[0] - (slot[0] >= right ? 4 : 8), bottom + 1};
    }

    private boolean inFrame(BooleanSupplier action)
    {
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) screen;
        int left = frame.windowedguis$getLeftPos();
        int top = frame.windowedguis$getTopPos();
        frame.windowedguis$setLeftPos(SPACE);
        frame.windowedguis$setTopPos(SPACE);
        try
        {
            return action.getAsBoolean();
        }
        finally
        {
            frame.windowedguis$setLeftPos(left);
            frame.windowedguis$setTopPos(top);
        }
    }

    private void place(int frameHeight, int x, int y)
    {
        int width = ((AbstractContainerScreenAccessor) screen).windowedguis$getImageWidth();
        boolean above = y == -LOOSE_SIZE;
        boolean before = x == -LOOSE_SIZE;
        if (above || y == frameHeight)
        {
            String end = x <= 0 ? "_LEFT" : x >= width - LOOSE_SIZE ? "_RIGHT" : "";
            int slotX = x <= 0 ? 8 : x >= width - LOOSE_SIZE ? width - 24 : Mth.clamp(x + 8, 12, width - 28);
            TrashSlotCompat.place(slotX, above ? -15 : frameHeight - 1, (above ? "ATTACH_TOP" : "ATTACH_BOTTOM") + end);
        }
        else if (before || x == width)
        {
            String end = y <= 0 ? "_TOP" : y >= frameHeight - LOOSE_SIZE ? "_BOTTOM" : "";
            int slotY = y <= 0 ? 7 : y >= frameHeight - LOOSE_SIZE ? frameHeight - 24 : Mth.clamp(y + 7, 11, frameHeight - 28);
            TrashSlotCompat.place(before ? -15 : width - 1, slotY, (before ? "ATTACH_LEFT" : "ATTACH_RIGHT") + end);
        }
        else TrashSlotCompat.place(x + 6, y + 6, "DEFAULT");
    }

    public Rect2i draw(GuiGraphicsExtractor gg, int frameHeight, int x, int y, double mx, double my)
    {
        Rect2i[] bounds = new Rect2i[1];
        place(frameHeight, x, y);
        inFrame(() ->
        {
            bounds[0] = drawInFrame(gg, mx, my);
            return true;
        });
        return bounds[0];
    }

    private Rect2i drawInFrame(GuiGraphicsExtractor gg, double mx, double my)
    {
        gg.pose().pushMatrix();
        gg.pose().translate(-SPACE, -SPACE);
        TrashSlotCompat.drawBackground(component, gg);
        gg.pose().popMatrix();
        Slot slot = TrashSlotCompat.slot();
        boolean hovered = isOverSlot(mx, my);
        if (hovered) drawHighlight(gg, HIGHLIGHT_BACK, slot);
        ((AbstractContainerScreenAccessor) screen).windowedguis$renderSlot(gg, slot, 0, 0);
        if (hovered) drawHighlight(gg, HIGHLIGHT_FRONT, slot);
        Rect2i drawn = TrashSlotCompat.bounds(component);
        return new Rect2i(drawn.getX() - SPACE, drawn.getY() - SPACE, drawn.getWidth(), drawn.getHeight());
    }

    private static void drawHighlight(GuiGraphicsExtractor gg, Identifier sprite, Slot slot)
    {
        gg.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, slot.x - 4, slot.y - 4, HIGHLIGHT_SIZE, HIGHLIGHT_SIZE);
    }

    public static boolean isOverSlot(double mx, double my)
    {
        Slot slot = TrashSlotCompat.slot();
        return mx >= slot.x - 1 && mx < slot.x + 17 && my >= slot.y - 1 && my < slot.y + 17;
    }

    public void click(double mx, double my, int button)
    {
        inFrame(() ->
        {
            TrashSlotCompat.during(component, () -> TrashSlotCompat.click(screen, mx + SPACE, my + SPACE, button));
            return true;
        });
    }

    public boolean useMouseKey(int button)
    {
        return TrashSlotCompat.during(component,
            () -> TrashSlotCompat.useMouseKey(screen, button));
    }

    public boolean duringKey(boolean overSlot, double mouseX, double mouseY, BooleanSupplier action)
    {
        if (!overSlot) return TrashSlotCompat.during(component, action);
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) screen;
        int left = frame.windowedguis$getLeftPos();
        int top = frame.windowedguis$getTopPos();
        Slot slot = TrashSlotCompat.slot();
        frame.windowedguis$setLeftPos((int) mouseX - slot.x - 8);
        frame.windowedguis$setTopPos((int) mouseY - slot.y - 8);
        try
        {
            return TrashSlotCompat.during(component, action);
        }
        finally
        {
            frame.windowedguis$setLeftPos(left);
            frame.windowedguis$setTopPos(top);
        }
    }
}

package me.guivnf.mods.windowedguis.compat.trashslot;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerScreenAccessor;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.inventory.Slot;

import java.util.function.BooleanSupplier;

public final class TrashSlotView
{
    private static final int SPACE = 64;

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
        return TrashSlotCompat.position(ownSettings, frame.windowedguis$getImageWidth(), frame.windowedguis$getImageHeight());
    }

    private boolean inFrame(int frameHeight, BooleanSupplier action)
    {
        AbstractContainerScreenAccessor frame = (AbstractContainerScreenAccessor) screen;
        int left = frame.windowedguis$getLeftPos();
        int top = frame.windowedguis$getTopPos();
        int height = frame.windowedguis$getImageHeight();
        int screenWidth = screen.width;
        int screenHeight = screen.height;
        int space = Math.max(frame.windowedguis$getImageWidth(), frameHeight) + 3 * SPACE;
        frame.windowedguis$setLeftPos(SPACE);
        frame.windowedguis$setTopPos(SPACE);
        frame.windowedguis$setImageHeight(frameHeight);
        screen.width = space;
        screen.height = space;
        try
        {
            return action.getAsBoolean();
        }
        finally
        {
            frame.windowedguis$setLeftPos(left);
            frame.windowedguis$setTopPos(top);
            frame.windowedguis$setImageHeight(height);
            screen.width = screenWidth;
            screen.height = screenHeight;
        }
    }

    public Rect2i draw(GuiGraphics gg, int frameHeight, int x, int y, double mx, double my)
    {
        Rect2i[] bounds = new Rect2i[1];
        inFrame(frameHeight, () ->
        {
            bounds[0] = drawInFrame(gg, x, y, mx, my);
            return true;
        });
        return bounds[0];
    }

    private Rect2i drawInFrame(GuiGraphics gg, int x, int y, double mx, double my)
    {
        TrashSlotCompat.place(x, y);
        gg.pose().pushPose();
        gg.pose().translate(-SPACE, -SPACE, 0);
        TrashSlotCompat.drawBackground(component, gg);
        gg.pose().popPose();
        Slot slot = TrashSlotCompat.slot();
        ((AbstractContainerScreenAccessor) screen).windowedguis$renderSlot(gg.pose(), slot);
        if (isOverSlot(mx, my)) AbstractContainerScreen.renderSlotHighlight(gg.pose(), slot.x, slot.y, 0);
        RenderSystem.enableDepthTest();
        Rect2i drawn = TrashSlotCompat.bounds(component);
        return new Rect2i(drawn.getX() - SPACE, drawn.getY() - SPACE, drawn.getWidth(), drawn.getHeight());
    }

    public static boolean isOverSlot(double mx, double my)
    {
        Slot slot = TrashSlotCompat.slot();
        return mx >= slot.x - 1 && mx < slot.x + 17 && my >= slot.y - 1 && my < slot.y + 17;
    }

    public void click(int frameHeight, double mx, double my, int button)
    {
        inFrame(frameHeight, () ->
        {
            TrashSlotCompat.during(component, () -> TrashSlotCompat.click(screen, mx + SPACE, my + SPACE, button));
            return true;
        });
    }

    public boolean useMouseKey(int button)
    {
        return TrashSlotCompat.during(component,
            () -> TrashSlotCompat.useKey(screen, InputConstants.Type.MOUSE, button));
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

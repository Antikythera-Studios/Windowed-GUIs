package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.Util;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;

import java.util.HashMap;
import java.util.Map;

public final class LandingFlash
{
    private static final long DURATION_MS = 700;
    private static final float ABOVE_ITEMS = 250f;

    private static final Map<Object, Long> LANDED = new HashMap<>();
    private static AbstractContainerMenu watched;
    private static int[] counts;

    private LandingFlash() {}

    private static Object identify(Slot slot)
    {
        return slot.container instanceof Inventory ? Integer.valueOf(slot.getContainerSlot()) : slot;
    }

    public static void beforeClick(AbstractContainerMenu menu, ClickType type)
    {
        watched = type == ClickType.QUICK_MOVE ? menu : null;
        if (watched != null) counts = menu.slots.stream().mapToInt(slot -> slot.getItem().getCount()).toArray();
    }

    public static void afterClick()
    {
        if (watched == null) return;
        long now = Util.getMillis();
        LANDED.values().removeIf(start -> now - start > DURATION_MS);
        for (int i = 0; i < Math.min(counts.length, watched.slots.size()); i++)
        {
            Slot slot = watched.slots.get(i);
            if (slot.getItem().getCount() > counts[i]) LANDED.put(identify(slot), now);
        }
        watched = null;
        counts = null;
    }

    static void forget()
    {
        LANDED.clear();
        watched = null;
    }

    static void render(GuiGraphics gg, Slot slot)
    {
        if (LANDED.isEmpty() || !slot.hasItem()) return;
        Long start = LANDED.get(identify(slot));
        if (start == null) return;
        float left = 1f - (Util.getMillis() - start) / (float) DURATION_MS;
        if (left <= 0f) return;
        gg.pose().pushPose();
        gg.pose().translate(0f, 0f, ABOVE_ITEMS);
        Sprite.LANDED.drawFaded(gg, slot.x, slot.y, left);
        gg.pose().popPose();
    }
}

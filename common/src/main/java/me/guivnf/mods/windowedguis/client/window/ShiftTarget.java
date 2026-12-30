package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;

import java.util.List;
import java.util.function.BooleanSupplier;

public final class ShiftTarget
{
    private static Tab target;
    private static boolean clickedByPlayer;
    private static boolean moving;

    private ShiftTarget() {}

    static boolean canBe(Window window)
    {
        return !window.isCreativeWindow() && !window.activeTab().isPlayerInventory()
            && window.getChild().getMenu().slots.stream().anyMatch(slot -> slot.container instanceof Inventory);
    }

    static boolean is(Window window)
    {
        return target != null && window.getTabs().contains(target);
    }

    static void toggle(Window window)
    {
        target = is(window) ? null : window.activeTab();
    }

    static void forget(Tab tab)
    {
        if (target == tab) target = null;
    }

    static void forget()
    {
        target = null;
    }

    static boolean whileClicking(BooleanSupplier click)
    {
        boolean outer = clickedByPlayer;
        clickedByPlayer = true;
        try
        {
            return click.getAsBoolean();
        }
        finally
        {
            clickedByPlayer = outer;
        }
    }

    public static boolean redirect(int slotId, ClickType type)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (type != ClickType.QUICK_MOVE || target == null || !clickedByPlayer || moving || player == null) return false;
        AbstractContainerMenu from = player.containerMenu;
        AbstractContainerMenu to = target.child.getMenu();
        if (from == to || !from.getCarried().isEmpty() || slotId < 0 || slotId >= from.slots.size()) return false;
        Slot slot = from.getSlot(slotId);
        if (!slot.hasItem() || !slot.mayPickup(player) || makesManyAtOnce(from, slot)) return false;

        moving = true;
        try
        {
            return slot.container instanceof Inventory ? moveFromInventory(slot, to) : moveThroughInventory(player, from, slot, to);
        }
        finally
        {
            moving = false;
            WindowManager.activate(from);
        }
    }

    private static boolean makesManyAtOnce(AbstractContainerMenu menu, Slot slot)
    {
        return slot instanceof ResultSlot || slot.container instanceof ResultContainer
            || menu instanceof MerchantMenu && !(slot.container instanceof Inventory);
    }

    private static boolean moveFromInventory(Slot slot, AbstractContainerMenu to)
    {
        Slot same = inventorySlot(to, slot.getContainerSlot());
        if (same == null) return false;
        click(to, same, ClickType.QUICK_MOVE);
        return true;
    }

    private static boolean moveThroughInventory(LocalPlayer player, AbstractContainerMenu from, Slot slot, AbstractContainerMenu to)
    {
        int free = freeInventorySlot(player, from, to);
        if (free < 0) return false;
        Slot stop = inventorySlot(from, free);
        boolean returnable = slot.mayPlace(slot.getItem());
        click(from, slot, ClickType.PICKUP);
        click(from, stop, ClickType.PICKUP);
        click(to, inventorySlot(to, free), ClickType.QUICK_MOVE);
        if (!returnable || !stop.hasItem()) return true;
        click(from, stop, ClickType.PICKUP);
        click(from, slot, ClickType.PICKUP);
        if (!from.getCarried().isEmpty()) click(from, stop, ClickType.PICKUP);
        return true;
    }

    private static int freeInventorySlot(LocalPlayer player, AbstractContainerMenu from, AbstractContainerMenu to)
    {
        List<?> items = player.getInventory().items;
        for (int i = items.size() - 1; i >= 0; i--)
        {
            Slot slot = player.getInventory().getItem(i).isEmpty() ? inventorySlot(from, i) : null;
            if (slot != null && !slot.hasItem() && inventorySlot(to, i) != null) return i;
        }
        return -1;
    }

    private static Slot inventorySlot(AbstractContainerMenu menu, int index)
    {
        for (Slot slot : menu.slots)
        {
            if (slot.container instanceof Inventory && slot.getContainerSlot() == index && slot.isActive()) return slot;
        }
        return null;
    }

    private static void click(AbstractContainerMenu menu, Slot slot, ClickType type)
    {
        Minecraft mc = Minecraft.getInstance();
        WindowManager.activate(menu);
        mc.gameMode.handleInventoryMouseClick(menu.containerId, slot.index, 0, type, mc.player);
    }
}

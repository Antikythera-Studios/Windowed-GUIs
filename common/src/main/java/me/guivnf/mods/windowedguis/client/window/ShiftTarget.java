package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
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
        return isContainer(window)
            && window.getChild().getMenu().slots.stream().anyMatch(slot -> slot.container instanceof Inventory);
    }

    static boolean isContainer(Window window)
    {
        return !window.isCreativeWindow() && !window.activeTab().isPlayerInventory();
    }

    static boolean is(Window window)
    {
        return target != null && window.getTabs().contains(target);
    }

    static void toggle(Window window)
    {
        target = is(window) ? null : window.activeTab();
        if (target != null) window.setGuarded(false);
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

    public static boolean redirect(int slotId, ContainerInput type)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (type != ContainerInput.QUICK_MOVE || target == null || !clickedByPlayer || moving || player == null) return false;
        AbstractContainerMenu from = player.containerMenu;
        AbstractContainerMenu to = target.child.getMenu();
        if (from == to || !from.getCarried().isEmpty() || slotId < 0 || slotId >= from.slots.size()) return false;
        Slot slot = from.getSlot(slotId);
        if (!slot.hasItem() || !slot.mayPickup(player) || Transfers.makesManyAtOnce(from, slot)) return false;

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

    private static boolean moveFromInventory(Slot slot, AbstractContainerMenu to)
    {
        Slot same = Transfers.inventorySlot(to, slot.getContainerSlot());
        if (same == null) return false;
        Transfers.click(to, same, ContainerInput.QUICK_MOVE);
        return true;
    }

    private static boolean moveThroughInventory(LocalPlayer player, AbstractContainerMenu from, Slot slot, AbstractContainerMenu to)
    {
        int free = freeInventorySlot(player, from, to);
        if (free < 0) return false;
        Slot stop = Transfers.inventorySlot(from, free);
        boolean returnable = slot.mayPlace(slot.getItem());
        Transfers.click(from, slot, ContainerInput.PICKUP);
        Transfers.click(from, stop, ContainerInput.PICKUP);
        Transfers.click(to, Transfers.inventorySlot(to, free), ContainerInput.QUICK_MOVE);
        if (!returnable || !stop.hasItem()) return true;
        Transfers.click(from, stop, ContainerInput.PICKUP);
        Transfers.click(from, slot, ContainerInput.PICKUP);
        if (!from.getCarried().isEmpty()) Transfers.click(from, stop, ContainerInput.PICKUP);
        return true;
    }

    private static int freeInventorySlot(LocalPlayer player, AbstractContainerMenu from, AbstractContainerMenu to)
    {
        List<?> items = player.getInventory().getNonEquipmentItems();
        for (int i = items.size() - 1; i >= 0; i--)
        {
            Slot slot = player.getInventory().getItem(i).isEmpty() ? Transfers.inventorySlot(from, i) : null;
            if (slot != null && !slot.hasItem() && Transfers.inventorySlot(to, i) != null) return i;
        }
        return -1;
    }
}

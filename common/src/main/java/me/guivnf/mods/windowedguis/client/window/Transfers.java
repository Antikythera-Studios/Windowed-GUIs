package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

final class Transfers
{
    private static final int LEFT = 0;
    private static final int RIGHT = 1;

    private Transfers() {}

    static boolean makesManyAtOnce(AbstractContainerMenu menu, Slot slot)
    {
        return slot instanceof ResultSlot || slot.container instanceof ResultContainer
            || menu instanceof MerchantMenu && !(slot.container instanceof Inventory);
    }

    static Slot inventorySlot(AbstractContainerMenu menu, int index)
    {
        for (Slot slot : menu.slots)
        {
            if (slot.container instanceof Inventory && slot.getContainerSlot() == index && slot.isActive()) return slot;
        }
        return null;
    }

    static void click(AbstractContainerMenu menu, Slot slot, int button, ContainerInput type)
    {
        Minecraft mc = Minecraft.getInstance();
        WindowManager.activate(menu);
        mc.gameMode.handleContainerInput(menu.containerId, slot.index, button, type, mc.player);
    }

    static void click(AbstractContainerMenu menu, Slot slot, ContainerInput type)
    {
        click(menu, slot, LEFT, type);
    }

    private static List<AbstractContainerMenu> storages()
    {
        List<AbstractContainerMenu> menus = new ArrayList<>();
        for (Window window : WindowManager.getAllOpenWindows())
        {
            if (window.isGuarded()) continue;
            for (Tab tab : window.getTabs()) if (!tab.isPlayerInventory()) menus.add(tab.child.getMenu());
        }
        return menus;
    }

    private static List<Slot> storageSlots(AbstractContainerMenu menu)
    {
        return menu.slots.stream().filter(slot -> !(slot.container instanceof Inventory) && !(slot.container instanceof CraftingContainer)
            && !makesManyAtOnce(menu, slot) && slot.isActive()).toList();
    }

    private static boolean holdsSame(Slot slot, ItemStack stack)
    {
        return ItemStack.isSameItemSameComponents(slot.getItem(), stack) && slot.mayPlace(stack);
    }

    private static boolean hasRoom(Slot slot, ItemStack stack)
    {
        ItemStack held = slot.getItem();
        if (held.isEmpty()) return slot.mayPlace(stack);
        return holdsSame(slot, stack) && held.getCount() < Math.min(slot.getMaxStackSize(stack), stack.getMaxStackSize());
    }

    private static boolean wants(AbstractContainerMenu menu, ItemStack stack)
    {
        List<Slot> slots = storageSlots(menu);
        return slots.stream().anyMatch(slot -> holdsSame(slot, stack)) && slots.stream().anyMatch(slot -> hasRoom(slot, stack));
    }

    static void deposit()
    {
        run(player ->
        {
            List<AbstractContainerMenu> storages = storages();
            for (int i = Inventory.getSelectionSize(); i < player.getInventory().getNonEquipmentItems().size(); i++)
            {
                for (AbstractContainerMenu menu : storages)
                {
                    Slot slot = inventorySlot(menu, i);
                    if (slot != null && slot.hasItem() && slot.mayPickup(player) && wants(menu, slot.getItem())) click(menu, slot, ContainerInput.QUICK_MOVE);
                }
            }
        });
    }

    static void restock()
    {
        run(player ->
        {
            List<AbstractContainerMenu> storages = storages();
            for (int i = 0; i < Inventory.getSelectionSize(); i++)
            {
                for (AbstractContainerMenu menu : storages)
                {
                    Slot slot = inventorySlot(menu, i);
                    if (slot != null && slot.hasItem() && slot.mayPickup(player)) fill(player, menu, slot);
                }
            }
        });
    }

    private static void fill(LocalPlayer player, AbstractContainerMenu menu, Slot slot)
    {
        for (Slot source : storageSlots(menu))
        {
            ItemStack stack = slot.getItem();
            if (stack.getCount() >= slot.getMaxStackSize(stack)) return;
            if (!source.mayPickup(player) || !holdsSame(source, stack)) continue;
            click(menu, source, ContainerInput.PICKUP);
            click(menu, slot, ContainerInput.PICKUP);
            if (!menu.getCarried().isEmpty()) click(menu, source, ContainerInput.PICKUP);
            if (!menu.getCarried().isEmpty()) return;
        }
    }

    private interface Job
    {
        void run(LocalPlayer player);
    }

    private static void run(Job job)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.containerMenu.getCarried().isEmpty()) return;
        keepingActive(player, () -> job.run(player));
    }

    private static void keepingActive(LocalPlayer player, Runnable action)
    {
        AbstractContainerMenu active = player.containerMenu;
        try
        {
            action.run();
        }
        finally
        {
            WindowManager.activate(active);
        }
    }

    static boolean isHolding()
    {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !player.containerMenu.getCarried().isEmpty();
    }

    static void drop(Window window, int button)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!isHolding() || window.isCreativeWindow()) return;
        keepingActive(player, () ->
        {
            AbstractContainerMenu menu = window.getChild().getMenu();
            WindowManager.activate(menu);
            if (window.activeTab().isPlayerInventory()) putInto(menu, inventorySlots(player, menu), button);
            else if (!passThroughInventory(player, menu, button)) putInto(menu, storageSlots(menu), button);
        });
    }

    private static List<Slot> inventorySlots(LocalPlayer player, AbstractContainerMenu menu)
    {
        List<Slot> slots = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getNonEquipmentItems().size(); i++)
        {
            Slot slot = inventorySlot(menu, i);
            if (slot != null) slots.add(slot);
        }
        return slots;
    }

    private static boolean passThroughInventory(LocalPlayer player, AbstractContainerMenu menu, int button)
    {
        List<Slot> slots = inventorySlots(player, menu);
        for (int i = slots.size() - 1; i >= 0; i--)
        {
            Slot stop = slots.get(i);
            if (stop.hasItem()) continue;
            click(menu, stop, button, ContainerInput.PICKUP);
            click(menu, stop, ContainerInput.QUICK_MOVE);
            for (int tries = 0; tries < 2 && stop.hasItem(); tries++) click(menu, stop, ContainerInput.PICKUP);
            return true;
        }
        return false;
    }

    private static void putInto(AbstractContainerMenu menu, List<Slot> slots, int button)
    {
        for (boolean empty : new boolean[]{false, true})
        {
            for (Slot slot : slots)
            {
                ItemStack held = menu.getCarried();
                if (held.isEmpty()) return;
                if (slot.hasItem() == empty || !hasRoom(slot, held)) continue;
                click(menu, slot, button, ContainerInput.PICKUP);
                if (button == RIGHT) return;
            }
        }
    }
}

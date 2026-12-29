package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.api.WindowedGuisApi;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

record ContainerStatus(float progress, boolean done, boolean full)
{
    static final ContainerStatus IDLE = new ContainerStatus(WindowedGuisApi.NOT_WORKING, false, false);
    private static final int SMALLEST_STORAGE = 9;

    static ContainerStatus of(AbstractContainerMenu menu)
    {
        Player player = Minecraft.getInstance().player;
        if (player == null || menu instanceof MerchantMenu) return IDLE;
        boolean done = false;
        int storage = 0;
        int filled = 0;
        for (Slot slot : menu.slots)
        {
            if (slot.container instanceof Inventory || slot.container instanceof ResultContainer || !slot.isActive()) continue;
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && !slot.mayPlace(stack))
            {
                done |= slot.mayPickup(player);
                continue;
            }
            storage++;
            if (!stack.isEmpty() && stack.getCount() >= slot.getMaxStackSize(stack)) filled++;
        }
        return new ContainerStatus(WindowedGuisApi.progressOf(menu), done, storage >= SMALLEST_STORAGE && filled == storage);
    }

    boolean isWorking()
    {
        return progress >= 0f;
    }

    ContainerStatus merge(ContainerStatus other)
    {
        return new ContainerStatus(Math.max(progress, other.progress), done || other.done, full || other.full);
    }
}

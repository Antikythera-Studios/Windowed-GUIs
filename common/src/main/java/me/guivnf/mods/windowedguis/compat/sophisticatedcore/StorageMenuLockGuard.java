package me.guivnf.mods.windowedguis.compat.sophisticatedcore;

import me.guivnf.mods.windowedguis.server.ServerMenuTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;

import java.lang.reflect.Field;
import java.util.Map;

public final class StorageMenuLockGuard
{
    private static final Class<?> STORAGE_BASE_CLS;
    private static final Field STORAGE_ITEM_SLOT_NUMBER;
    private static final Field SHOULD_LOCK_STORAGE_ITEM_SLOT;
    private static final boolean PRESENT;

    static
    {
        Class<?> cls = null;
        Field slotNumF = null;
        Field shouldLockF = null;
        try
        {
            cls = Class.forName(
                "net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase");
            slotNumF = cls.getDeclaredField("storageItemSlotNumber");
            slotNumF.setAccessible(true);
            shouldLockF = cls.getDeclaredField("shouldLockStorageItemSlot");
            shouldLockF.setAccessible(true);
        }
        catch (Throwable ignored)
        {
            cls = null;
            slotNumF = null;
            shouldLockF = null;
        }
        STORAGE_BASE_CLS = cls;
        STORAGE_ITEM_SLOT_NUMBER = slotNumF;
        SHOULD_LOCK_STORAGE_ITEM_SLOT = shouldLockF;
        PRESENT = cls != null && slotNumF != null && shouldLockF != null;
    }

    private StorageMenuLockGuard() {}

    public static boolean isPresent() { return PRESENT; }

    public static boolean isClickBlockedByOpenStorage(
        ServerPlayer player, int containerId, int slotNum)
    {
        if (!PRESENT || player == null) return false;

        if (containerId != 0) return false;
        if (slotNum < 0) return false;

        AbstractContainerMenu invMenu = player.inventoryMenu;
        if (slotNum >= invMenu.slots.size()) return false;
        Slot clickedSlot = invMenu.slots.get(slotNum);
        if (clickedSlot.container != player.getInventory()) return false;
        int clickedInvIndex = clickedSlot.getContainerSlot();

        Map<Integer, AbstractContainerMenu> tracker = ServerMenuTracker.get(player);
        if (tracker == null) return false;
        for (AbstractContainerMenu m : tracker.values())
        {
            if (!STORAGE_BASE_CLS.isInstance(m)) continue;
            try
            {
                boolean shouldLock = SHOULD_LOCK_STORAGE_ITEM_SLOT.getBoolean(m);
                if (!shouldLock) continue;
                int safeSlotNum = STORAGE_ITEM_SLOT_NUMBER.getInt(m);
                if (safeSlotNum < 0 || safeSlotNum >= m.slots.size()) continue;
                Slot safeSlot = m.slots.get(safeSlotNum);
                if (safeSlot.container != player.getInventory()) continue;
                if (safeSlot.getContainerSlot() == clickedInvIndex) return true;
            }
            catch (Throwable ignored) {}
        }
        return false;
    }
}

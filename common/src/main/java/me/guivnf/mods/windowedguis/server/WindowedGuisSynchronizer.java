package me.guivnf.mods.windowedguis.server;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerSynchronizer;
import net.minecraft.world.item.ItemStack;

public final class WindowedGuisSynchronizer implements ContainerSynchronizer
{
    private final ServerPlayer player;

    public WindowedGuisSynchronizer(ServerPlayer player)
    {
        this.player = player;
    }

    @Override
    public void sendInitialData(AbstractContainerMenu menu,
                                NonNullList<ItemStack> items,
                                ItemStack carried,
                                int[] dataSlots)
    {
        WindowedGuisMod.debug(
            "[WG-sync-INIT] menu.id={} slots={} carried={} dataSlots.len={}",
            menu.containerId, items.size(), itemStr(carried),
            dataSlots == null ? -1 : dataSlots.length);
        try
        {
            player.connection.send(
                new ClientboundContainerSetContentPacket(menu.containerId, menu.incrementStateId(), items, carried));
            if (dataSlots != null)
            {
                for (int i = 0; i < dataSlots.length; i++)
                {
                    player.connection.send(
                        new ClientboundContainerSetDataPacket(menu.containerId, i, dataSlots[i]));
                }
            }
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-sync-INIT] failed for menu.id=" + menu.containerId, t);
        }
    }

    @Override
    public void sendSlotChange(AbstractContainerMenu menu, int slot, ItemStack stack)
    {
        try
        {
            player.connection.send(
                new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), slot, stack));
            WindowedGuisMod.debug(
                "[WG-sync-SLOT] menu.id={} slot={} item={}",
                menu.containerId, slot, itemStr(stack));
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-sync-SLOT] failed menu.id=" + menu.containerId + " slot=" + slot, t);
        }
    }

    @Override
    public void sendCarriedChange(AbstractContainerMenu menu, ItemStack carried)
    {
        try
        {
            player.connection.send(
                new ClientboundContainerSetSlotPacket(-1, menu.incrementStateId(), -1, carried));
            WindowedGuisMod.debug(
                "[WG-sync-CARRIED] menu.id={} carried={}",
                menu.containerId, itemStr(carried));
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-sync-CARRIED] failed menu.id=" + menu.containerId, t);
        }
    }

    @Override
    public void sendDataChange(AbstractContainerMenu menu, int id, int value)
    {
        try
        {
            player.connection.send(new ClientboundContainerSetDataPacket(menu.containerId, id, value));
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-sync-DATA] failed menu.id=" + menu.containerId + " id=" + id, t);
        }
    }

    private static String itemStr(ItemStack s)
    {
        if (s == null || s.isEmpty()) return "EMPTY";
        return s.getCount() + "x " + McCompat.itemPath(s);
    }
}

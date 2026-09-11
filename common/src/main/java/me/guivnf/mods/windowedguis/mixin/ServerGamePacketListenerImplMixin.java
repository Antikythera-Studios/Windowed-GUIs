package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.server.ServerMenuTracker;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
    implements me.guivnf.mods.windowedguis.server.MenuSwapHolder
{
    static {
        WindowedGuisMod.debug("[WG-server] ServerGamePacketListenerImplMixin <clinit> reached");
    }

    @Unique
    private static final AtomicInteger windowedguis$tickCounter = new AtomicInteger();

    @Unique
    private AbstractContainerMenu windowedguis$savedMenu;

    @Unique
    private ServerPlayer windowedguis$getPlayer()
    {
        try { return ((ServerGamePacketListenerImpl) (Object) this).getPlayer(); }
        catch (Throwable t) { return null; }
    }

    @Unique
    private AbstractContainerMenu windowedguis$resolveTarget(int id)
    {
        ServerPlayer player = windowedguis$getPlayer();
        if (player == null) return null;
        try
        {

            if (id == 0 && player.containerMenu != player.inventoryMenu)
            {
                return player.inventoryMenu;
            }
            Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(player);
            if (map == null) return null;
            AbstractContainerMenu t = map.get(id);
            return (t != null && t != player.containerMenu) ? t : null;
        }
        catch (Throwable t) { return null; }
    }

    @Unique
    private void windowedguis$swapIn(AbstractContainerMenu target)
    {
        windowedguis$restoreSwappedMenu();
        if (target == null) return;
        ServerPlayer player = windowedguis$getPlayer();
        if (player == null) return;
        windowedguis$savedMenu = player.containerMenu;
        player.containerMenu = target;
    }

    @Unique
    private void windowedguis$swapOut()
    {
        if (windowedguis$savedMenu != null)
        {
            ServerPlayer player = windowedguis$getPlayer();
            if (player != null)
            {
                try { player.containerMenu = windowedguis$savedMenu; } catch (Throwable ignored) {}
            }
            windowedguis$savedMenu = null;
        }
    }

    @Override
    public void windowedguis$restoreSwappedMenu()
    {
        if (windowedguis$savedMenu == null) return;
        WindowedGuisMod.LOGGER.warn(
            "[WG-server] a packet handler exited without restoring the active menu"
            + " (id={}); restoring it before the container validity check",
            windowedguis$savedMenu.containerId);
        windowedguis$swapOut();
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void windowedguis$listenerTick(CallbackInfo ci)
    {
        windowedguis$restoreSwappedMenu();
        int n = windowedguis$tickCounter.incrementAndGet();
        if (n == 1 || n % 200 == 0)
        {
            WindowedGuisMod.debug("[WG-server] listener tick #{} (mixin is alive)", n);
        }
    }

    @Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
    private void windowedguis$enforceStorageItemLock(ServerboundContainerClickPacket packet, CallbackInfo ci)
    {
        ServerPlayer p = windowedguis$getPlayer();
        if (p == null) return;
        if (me.guivnf.mods.windowedguis.compat.sophisticatedcore.StorageMenuLockGuard
                .isClickBlockedByOpenStorage(p, packet.getContainerId(), packet.getSlotNum()))
        {
            WindowedGuisMod.debug(
                "[WG-server] handleContainerClick BLOCKED - slot {} is locked by an open windowed StorageContainerMenuBase",
                packet.getSlotNum());

            try { p.inventoryMenu.sendAllDataToRemote(); } catch (Throwable ignored) {}
            ci.cancel();
        }
    }

    @Inject(method = "handleContainerClick", at = @At("HEAD"))
    private void windowedguis$preClick(ServerboundContainerClickPacket packet, CallbackInfo ci)
    {
        ServerPlayer p = windowedguis$getPlayer();
        WindowedGuisMod.debug(
            "[WG-s-CLK-PRE] pkt.id={} pkt.slot={} pkt.btn={} pkt.type={} pkt.stateId={} pkt.carried={} server.activeMenu.id={} server.activeCarried={}",
            packet.getContainerId(), packet.getSlotNum(), packet.getButtonNum(),
            packet.getClickType(), packet.getStateId(),
            windowedguis$itemStr(packet.getCarriedItem()),
            (p != null && p.containerMenu != null) ? p.containerMenu.containerId : -1,
            (p != null && p.containerMenu != null) ? windowedguis$itemStr(p.containerMenu.getCarried()) : "?");
        try { windowedguis$swapIn(windowedguis$resolveTarget(packet.getContainerId())); }
        catch (Throwable t) { WindowedGuisMod.LOGGER.warn("[WG-s-CLK-PRE] failed", t); }
    }

    @Inject(method = "handleContainerClick", at = @At("RETURN"))
    private void windowedguis$postClick(ServerboundContainerClickPacket packet, CallbackInfo ci)
    {
        try
        {
            ServerPlayer player = windowedguis$getPlayer();
            if (player != null && player.containerMenu != null)
            {
                AbstractContainerMenu active = player.containerMenu;
                ItemStack carried = active.getCarried();
                WindowedGuisMod.debug(
                    "[WG-s-CLK-POST] clickedMenu.id={} carriedAfter={}",
                    active.containerId, windowedguis$itemStr(carried));
                windowedguis$syncCarriedToAll(player, active, carried);
                windowedguis$broadcastChangesExcept(player, active);
            }
        }
        catch (Throwable t) { WindowedGuisMod.LOGGER.warn("[WG-s-CLK-POST] failed", t); }
        try { windowedguis$swapOut(); } catch (Throwable ignored) {}
    }

    @Unique
    private void windowedguis$broadcastChangesExcept(ServerPlayer player, AbstractContainerMenu except)
    {
        StringBuilder ids = new StringBuilder();

        Map<Integer, AbstractContainerMenu> menus = ServerMenuTracker.get(player);
        if (menus != null)
        {
            java.util.Iterator<Map.Entry<Integer, AbstractContainerMenu>> it = menus.entrySet().iterator();
            while (it.hasNext())
            {
                Map.Entry<Integer, AbstractContainerMenu> e = it.next();
                AbstractContainerMenu m = e.getValue();
                if (m == except) continue;
                me.guivnf.mods.windowedguis.server.BroadcastGuard.closeRequestedDuringBroadcast = false;
                me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = true;
                try
                {
                    m.broadcastChanges();
                    ids.append(m.containerId).append(',');
                }
                catch (Throwable ignored) {}
                finally
                {
                    me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = false;
                }
                if (me.guivnf.mods.windowedguis.server.BroadcastGuard.closeRequestedDuringBroadcast)
                {
                    WindowedGuisMod.debug(
                        "[WG-s-BCAST] dropping tracked menu id={} - broadcast triggered closeContainer",
                        m.containerId);
                    try { m.removed(player); } catch (Throwable ignored) {}
                    try
                    {
                        player.connection.send(
                            new net.minecraft.network.protocol.game.ClientboundContainerClosePacket(m.containerId));
                    }
                    catch (Throwable ignored) {}
                    it.remove();
                }
            }
        }
        if (player.inventoryMenu != except)
        {

            me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = true;
            try { player.inventoryMenu.broadcastChanges(); ids.append("inv,"); }
            catch (Throwable ignored) {}
            finally
            {
                me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = false;
            }
        }
        WindowedGuisMod.debug("[WG-s-BCAST] forced on=[{}]", ids);
    }

    @Unique
    private static String windowedguis$itemStr(ItemStack s)
    {
        if (s == null || s.isEmpty()) return "EMPTY";
        return s.getCount() + "x " + McCompat.itemPath(s);
    }

    @Unique
    private void windowedguis$syncCarriedToAll(ServerPlayer player,
                                                AbstractContainerMenu except,
                                                ItemStack carried)
    {
        StringBuilder ids = new StringBuilder();
        Map<Integer, AbstractContainerMenu> menus = ServerMenuTracker.get(player);
        if (menus != null)
        {
            for (AbstractContainerMenu m : menus.values())
            {
                if (m != except)
                {
                    try { m.setCarried(carried.copy()); ids.append(m.containerId).append(','); } catch (Throwable ignored) {}
                }
            }
        }
        if (player.inventoryMenu != except)
        {
            try { player.inventoryMenu.setCarried(carried.copy()); ids.append("inv,"); } catch (Throwable ignored) {}
        }
        if (windowedguis$savedMenu != null
            && windowedguis$savedMenu != except
            && windowedguis$savedMenu != player.inventoryMenu)
        {
            try { windowedguis$savedMenu.setCarried(carried.copy()); ids.append("saved,"); } catch (Throwable ignored) {}
        }
        WindowedGuisMod.debug("[WG-s-CARRY-SYNC] from={} item={} synced=[{}]",
            except.containerId, windowedguis$itemStr(carried), ids);
    }

    @Inject(method = "handleContainerButtonClick", at = @At("HEAD"))
    private void windowedguis$preButtonClick(ServerboundContainerButtonClickPacket packet, CallbackInfo ci)
    {
        try { windowedguis$swapIn(windowedguis$resolveTarget(packet.containerId())); }
        catch (Throwable ignored) {}
    }

    @Inject(method = "handleContainerButtonClick", at = @At("RETURN"))
    private void windowedguis$postButtonClick(ServerboundContainerButtonClickPacket packet, CallbackInfo ci)
    {
        try
        {
            ServerPlayer player = windowedguis$getPlayer();
            if (player != null && player.containerMenu != null)
            {
                windowedguis$broadcastChangesExcept(player, player.containerMenu);
            }
        }
        catch (Throwable ignored) {}
        try { windowedguis$swapOut(); } catch (Throwable ignored) {}
    }

    @Inject(method = "handleSetCreativeModeSlot", at = @At("RETURN"))
    private void windowedguis$afterCreativeSlot(
        net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket packet,
        CallbackInfo ci)
    {
        try
        {
            ServerPlayer player = windowedguis$getPlayer();
            if (player == null) return;
            ItemStack carried = player.inventoryMenu.getCarried();
            WindowedGuisMod.debug(
                "[WG-s-CREATIVE] handleSetCreativeModeSlot slot={} -> broadcast carried={} to all menus",
                packet.slotNum(),
                carried == null || carried.isEmpty() ? "EMPTY"
                    : carried.getCount() + "x "
                      + McCompat.itemPath(carried));
            windowedguis$syncCarriedToAll(player, player.inventoryMenu, carried);
            windowedguis$broadcastChangesExcept(player, player.inventoryMenu);
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-s-CREATIVE] afterCreativeSlot failed", t);
        }
    }

    @Inject(
        method = "handleContainerClose",
        at = @At("HEAD"))
    private void windowedguis$routeClose(ServerboundContainerClosePacket packet, CallbackInfo ci)
    {
        WindowedGuisMod.debug("[WG-server] handleContainerClose ENTRY id={}", packet.getContainerId());
        ServerPlayer player = windowedguis$getPlayer();
        if (player == null)
        {
            WindowedGuisMod.LOGGER.warn("[WG-server] handleContainerClose: player is null");
            return;
        }
        try
        {
            int id = packet.getContainerId();
            Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(player);
            WindowedGuisMod.debug(
                "[WG-server] handleContainerClose id={} trackerKeys={} serverContainerMenu={}",
                id,
                (map != null ? map.keySet() : "<no-tracker>"),
                player.containerMenu != null
                    ? player.containerMenu.containerId + "/" + player.containerMenu.getClass().getSimpleName()
                    : "null");
            if (map == null) return;
            AbstractContainerMenu target = map.get(id);
            if (target == null)
            {

                if (id == 0)
                {
                    WindowedGuisMod.debug("[WG-server] handleContainerClose: id 0 close cancelled (would have closed active menu)");
                    ci.cancel();
                    return;
                }
                WindowedGuisMod.debug("[WG-server] handleContainerClose: id {} not in tracker, falling through to vanilla", id);
                return;
            }
            try
            {
                target.removed(player);
                WindowedGuisMod.debug("[WG-server] target.removed() ran for id={}", id);
            }
            catch (Throwable t)
            {
                WindowedGuisMod.LOGGER.warn("[WG-server] target.removed() threw", t);
            }
            map.remove(id);
            if (player.containerMenu == target)
            {
                player.containerMenu = player.inventoryMenu;
            }

        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-server] routeClose failed", t);
        }
    }
}

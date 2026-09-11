package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.server.ServerMenuTracker;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;
import java.util.Map;
import java.util.OptionalInt;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin
{

    @org.spongepowered.asm.mixin.Unique
    private boolean windowedguis$suppressNextClose;

    @Inject(method = "openMenu", at = @At("HEAD"))
    private void windowedguis$beginOpenMenu(MenuProvider provider,
                                             CallbackInfoReturnable<OptionalInt> cir)
    {
        windowedguis$suppressNextClose = true;
    }

    @Inject(method = "openMenu", at = @At("RETURN"))
    private void windowedguis$trackNewMenu(MenuProvider provider,
                                            CallbackInfoReturnable<OptionalInt> cir)
    {
        windowedguis$suppressNextClose = false;
        try
        {
            ServerPlayer self = (ServerPlayer) (Object) this;
            AbstractContainerMenu m = self.containerMenu;
            if (m != null && m != self.inventoryMenu)
            {
                ServerMenuTracker.getOrCreate(self).put(m.containerId, m);
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-server] tracked menu id={} class={}",
                    m.containerId, m.getClass().getSimpleName());
                windowedguis$forceVanillaSynchronizer(self, m);
            }
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG-server] trackNewMenu failed", t);
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private static void windowedguis$forceVanillaSynchronizer(ServerPlayer player, AbstractContainerMenu menu)
    {
        try
        {
            me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerMenuAccessor acc =
                (me.guivnf.mods.windowedguis.mixin.accessor.AbstractContainerMenuAccessor) menu;
            net.minecraft.world.inventory.ContainerSynchronizer current = acc.windowedguis$getSynchronizer();
            if (current instanceof me.guivnf.mods.windowedguis.server.WindowedGuisSynchronizer) return;

            if (current != null)
            {
                String name = current.getClass().getName();
                if (name.startsWith("net.p3pp3rf1y.sophisticatedcore."))
                {
                    return;
                }
            }
            me.guivnf.mods.windowedguis.server.WindowedGuisSynchronizer ours =
                new me.guivnf.mods.windowedguis.server.WindowedGuisSynchronizer(player);
            acc.windowedguis$setSynchronizerField(ours);
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-server] forced WindowedGuisSynchronizer onto menu.id={} (was {})",
                menu.containerId,
                current == null ? "null" : current.getClass().getSimpleName());
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG-server] forceVanillaSynchronizer failed for menu.id=" + menu.containerId, t);
        }
    }

    @Inject(method = "doCloseContainer", at = @At("HEAD"), cancellable = true)
    private void windowedguis$preserveTrackedOnDirectClose(CallbackInfo ci)
    {
        ServerPlayer self = (ServerPlayer) (Object) this;
        try
        {
            AbstractContainerMenu cm = self.containerMenu;
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-server] ServerPlayer.doCloseContainer called - containerMenu id={}",
                cm != null ? cm.containerId : -1);
            if (cm == null || cm == self.inventoryMenu) return;
            Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.get(self);
            if (map == null) return;
            if (map.get(cm.containerId) == cm)
            {
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-server] doCloseContainer SKIPPED - preserving tracked windowed menu id={}"
                    + " (probably a mod bypassing openMenu calling doCloseContainer directly)",
                    cm.containerId);
                ci.cancel();
            }
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG-server] preserveTrackedOnDirectClose failed", t);
        }
    }

    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void windowedguis$onCloseContainer(CallbackInfo ci)
    {
        if (windowedguis$suppressNextClose)
        {
            windowedguis$suppressNextClose = false;
            ci.cancel();
            return;
        }
        me.guivnf.mods.windowedguis.server.BroadcastGuard.closeRequestedDuringBroadcast = true;
        if (me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-server] ServerPlayer.closeContainer called inside tracked broadcast - CANCELLED"
                + " (let the broadcast wrapper close the right menu instead)");
            ci.cancel();
            return;
        }

        ServerPlayer self = (ServerPlayer) (Object) this;
        AbstractContainerMenu cm = self.containerMenu;
        if (cm != null && cm != self.inventoryMenu)
        {
            Map<Integer, AbstractContainerMenu> tracked = ServerMenuTracker.get(self);
            if (tracked != null && tracked.get(cm.containerId) == cm)
            {
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-server] closeContainer CANCELLED for tracked windowed menu id={}"
                    + " - vanilla sends the close packet before doCloseContainer, which would"
                    + " have made the client discard a window the server is still holding",
                    cm.containerId);
                ci.cancel();
                return;
            }
        }
        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
            "[WG-server] ServerPlayer.closeContainer called");
    }

    @org.spongepowered.asm.mixin.Unique
    private int windowedguis$periodicSyncTick = 0;

    @Inject(method = "tick", at = @At("HEAD"))
    private void windowedguis$tickAllMenus(CallbackInfo ci)
    {
        ServerPlayer self = (ServerPlayer) (Object) this;

        try
        {
            if (self.connection instanceof me.guivnf.mods.windowedguis.server.MenuSwapHolder h)
            {
                h.windowedguis$restoreSwappedMenu();
            }
        }
        catch (Throwable ignored) {}

        try
        {
            AbstractContainerMenu active = self.containerMenu;
            if (active != null && active != self.inventoryMenu)
            {
                Map<Integer, AbstractContainerMenu> map = ServerMenuTracker.getOrCreate(self);
                if (!map.containsKey(active.containerId))
                {
                    map.put(active.containerId, active);
                    int slotCount = active.slots == null ? -1 : active.slots.size();
                    me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                        "[WG-server] late-tracked menu id={} class={} slots={} (bypassed openMenu)",
                        active.containerId, active.getClass().getSimpleName(), slotCount);

                    if (active.slots != null)
                    {
                        StringBuilder sb = new StringBuilder();
                        int n = Math.min(active.slots.size(), 10);
                        for (int i = 0; i < n; i++)
                        {
                            net.minecraft.world.item.ItemStack s = active.slots.get(i).getItem();
                            sb.append(i).append(':');
                            if (s.isEmpty()) sb.append("EMPTY");
                            else sb.append(s.getCount()).append('x').append(
                                McCompat.itemPath(s));
                            sb.append(' ');
                        }
                        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                            "[WG-server] late-tracked id={} slot-sample: {}",
                            active.containerId, sb);
                    }
                    windowedguis$forceVanillaSynchronizer(self, active);
                }
            }
        }
        catch (Throwable t)
        {
            me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                "[WG-server] late-track failed", t);
        }

        Map<Integer, AbstractContainerMenu> menus;
        try { menus = ServerMenuTracker.get(self); }
        catch (Throwable t) { return; }
        if (menus == null || menus.isEmpty()) return;

        boolean fullSync = (++windowedguis$periodicSyncTick % 100 == 0);

        Iterator<Map.Entry<Integer, AbstractContainerMenu>> it = menus.entrySet().iterator();
        while (it.hasNext())
        {
            Map.Entry<Integer, AbstractContainerMenu> e = it.next();
            AbstractContainerMenu m = e.getValue();
            try
            {

                windowedguis$forceVanillaSynchronizer(self, m);
                if (m != self.containerMenu)
                {
                    me.guivnf.mods.windowedguis.server.BroadcastGuard.closeRequestedDuringBroadcast = false;
                    me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = true;
                    try
                    {
                        m.broadcastChanges();
                    }
                    finally
                    {
                        me.guivnf.mods.windowedguis.server.BroadcastGuard.inTrackedBroadcastLoop = false;
                    }
                    if (me.guivnf.mods.windowedguis.server.BroadcastGuard.closeRequestedDuringBroadcast)
                    {

                        me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                            "[WG-server] dropping tracked menu id={} - its broadcastChanges triggered closeContainer",
                            m.containerId);
                        try { m.removed(self); } catch (Throwable ignored) {}
                        try {
                            self.connection.send(new ClientboundContainerClosePacket(m.containerId));
                        } catch (Throwable ignored) {}
                        it.remove();
                        continue;
                    }
                }
                if (fullSync)
                {
                    try { m.sendAllDataToRemote(); } catch (Throwable ignored) {}
                }

                double cfgDist = me.guivnf.mods.windowedguis.config.WindowedGuisServerConfig.autoCloseDistance;
                if (cfgDist > 0
                    && m != self.containerMenu
                    && !m.stillValid(self))
                {
                    me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                        "[WG-server] auto-closing tracked menu id={} class={} - stillValid()==false",
                        m.containerId, m.getClass().getSimpleName());
                    m.removed(self);
                    self.connection.send(new ClientboundContainerClosePacket(m.containerId));
                    it.remove();
                }
            }
            catch (Throwable t)
            {
                if (m != self.containerMenu)
                {
                    me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                        "[WG-server] dropping tracked menu id=" + m.containerId
                        + " class=" + m.getClass().getSimpleName()
                        + " - it threw during the per-tick sync", t);
                    try { m.removed(self); } catch (Throwable ignored) {}
                    try {
                        self.connection.send(new ClientboundContainerClosePacket(m.containerId));
                    } catch (Throwable ignored) {}
                    it.remove();
                }
                else
                {
                    me.guivnf.mods.windowedguis.WindowedGuisMod.LOGGER.warn(
                        "[WG-server] active menu id=" + m.containerId
                        + " threw during the per-tick sync (kept)", t);
                }
            }
        }
    }

}

package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin
{
    @Inject(method = "handleContainerClose", at = @At("HEAD"))
    private void windowedguis$onServerCloseHead(ClientboundContainerClosePacket packet, CallbackInfo ci)
    {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        int activeId = (mc.player != null && mc.player.containerMenu != null)
            ? mc.player.containerMenu.containerId : -99;
        WindowedGuisMod.debug(
            "[WG-c-RCV-CLOSE] from-server id={} (activeContainerMenu.id={})",
            packet.getContainerId(), activeId);
    }

    @Inject(method = "handleContainerClose", at = @At("RETURN"))
    private void windowedguis$onServerClose(ClientboundContainerClosePacket packet, CallbackInfo ci)
    {
        WindowManager.handleServerClose(packet.getContainerId());
    }

    @Inject(method = "handleContainerSetSlot", at = @At("HEAD"), cancellable = true)
    private void windowedguis$routeSetSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci)
    {
        int id = packet.getContainerId();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        int activeId = (mc.player != null && mc.player.containerMenu != null)
            ? mc.player.containerMenu.containerId : -99;
        WindowedGuisMod.debug(
            "[WG-c-RCV-SLOT] id={} slot={} stateId={} item={} (active={})",
            id, packet.getSlot(), packet.getStateId(), windowedguis$itemStr(packet.getItem()), activeId);
        if (id == -1)
        {
            WindowManager.broadcastCarriedToAll(packet.getItem());
            return;
        }
        if (id <= 0)
        {
            WindowedGuisMod.debug("[WG-c-RCV-SLOT] id<=0 - letting vanilla handle (inventoryMenu route)");
            return;
        }
        AbstractContainerMenu menu = WindowManager.findMenuByContainerId(id);
        if (menu == null)
        {
            WindowedGuisMod.debug("[WG-c-RCV-SLOT] no tracked menu for id={} - letting vanilla handle", id);
            return;
        }
        if (mc.player != null && id == activeId)
        {
            WindowedGuisMod.debug("[WG-c-RCV-SLOT] id={} is active - letting vanilla handle", id);
            return;
        }
        try
        {
            menu.setItem(packet.getSlot(), packet.getStateId(), packet.getItem());
            WindowedGuisMod.debug(
                "[WG-c-RCV-SLOT] routed to tracked menu id={} class={} slot={}",
                id, menu.getClass().getSimpleName(), packet.getSlot());
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-c-RCV-SLOT] setItem threw for tracked menu id=" + id, t);
        }
        ci.cancel();
    }

    private static String windowedguis$itemStr(ItemStack s)
    {
        if (s == null || s.isEmpty()) return "EMPTY";
        return s.getCount() + "x " + McCompat.itemPath(s);
    }

    @Inject(method = "handleContainerContent", at = @At("HEAD"), cancellable = true)
    private void windowedguis$routeContent(ClientboundContainerSetContentPacket packet, CallbackInfo ci)
    {
        int id = packet.getContainerId();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        int activeId = (mc.player != null && mc.player.containerMenu != null)
            ? mc.player.containerMenu.containerId : -99;
        WindowedGuisMod.debug(
            "[WG-c-RCV-CONTENT] id={} stateId={} slots={} carried={} (active={})",
            id, packet.getStateId(), packet.getItems().size(),
            windowedguis$itemStr(packet.getCarriedItem()), activeId);
        if (id <= 0)
        {
            WindowedGuisMod.debug("[WG-c-RCV-CONTENT] id<=0 - letting vanilla handle");
            return;
        }
        if (mc.player != null && id == activeId)
        {
            WindowedGuisMod.debug("[WG-c-RCV-CONTENT] id={} is active - letting vanilla handle", id);
            return;
        }
        AbstractContainerMenu menu = WindowManager.findMenuByContainerId(id);
        if (menu == null)
        {
            WindowedGuisMod.debug("[WG-c-RCV-CONTENT] no tracked menu for id={} - letting vanilla handle", id);
            return;
        }
        try
        {
            menu.initializeContents(packet.getStateId(), packet.getItems(), packet.getCarriedItem());
            WindowedGuisMod.debug(
                "[WG-c-RCV-CONTENT] routed to tracked menu id={} class={} slots={}",
                id, menu.getClass().getSimpleName(), packet.getItems().size());
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG-c-RCV-CONTENT] initializeContents threw for id=" + id, t);
        }
        ci.cancel();
    }

    @Inject(method = "handleContainerSetData", at = @At("HEAD"), cancellable = true)
    private void windowedguis$routeData(ClientboundContainerSetDataPacket packet, CallbackInfo ci)
    {
        int id = packet.getContainerId();
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player != null && mc.player.containerMenu != null
            && id == mc.player.containerMenu.containerId) return;
        AbstractContainerMenu menu = WindowManager.findMenuByContainerId(id);
        if (menu == null) return;
        try
        {
            menu.setData(packet.getId(), packet.getValue());
        }
        catch (Throwable ignored) {}
        ci.cancel();
    }
}

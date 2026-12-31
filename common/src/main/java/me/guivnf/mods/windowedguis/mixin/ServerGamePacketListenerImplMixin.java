package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundContainerSlotStateChangedPacket;
import net.minecraft.network.protocol.game.ServerboundPlaceRecipePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin
{
    @Unique
    private static final String ON_MAIN_THREAD =
        "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread("
        + "Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;"
        + "Lnet/minecraft/server/level/ServerLevel;)V";

    @Shadow public ServerPlayer player;

    @Unique
    private AbstractContainerMenu windowedguis$resolve(int containerId)
    {
        AbstractContainerMenu menu = MenuSession.of(player).get(containerId);
        if (menu == null && player.containerMenu.containerId != containerId)
        {
            player.connection.send(new ClientboundContainerClosePacket(containerId));
            MenuSession.of(player).markClientOutdated();
        }
        return menu;
    }

    @Inject(method = "handleContainerClick",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER))
    private void windowedguis$beforeClick(ServerboundContainerClickPacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = windowedguis$resolve(packet.getContainerId());
        if (menu == null) return;
        if (!menu.stillValid(player) || !menu.isValidSlotIndex(packet.getSlotNum()))
        {
            menu.sendAllDataToRemote();
            MenuSession.of(player).markClientOutdated();
            return;
        }
        MenuSession session = MenuSession.of(player);
        session.beforeClick(menu, packet.getSlotNum(), packet.getButtonNum(), packet.getClickType());
        session.enter(menu);
        session.acceptPrediction(menu, packet);
    }

    @Inject(method = "handleContainerClick", at = @At("RETURN"))
    private void windowedguis$afterClick(ServerboundContainerClickPacket packet, CallbackInfo ci)
    {
        MenuSession.of(player).exit();
    }

    @Inject(method = "handleContainerButtonClick",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER))
    private void windowedguis$beforeButton(ServerboundContainerButtonClickPacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = windowedguis$resolve(packet.containerId());
        if (menu != null) MenuSession.of(player).enter(menu);
    }

    @Inject(method = "handleContainerButtonClick", at = @At("RETURN"))
    private void windowedguis$afterButton(ServerboundContainerButtonClickPacket packet, CallbackInfo ci)
    {
        MenuSession.of(player).exit();
    }

    @Inject(method = "handlePlaceRecipe",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER))
    private void windowedguis$beforeRecipe(ServerboundPlaceRecipePacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = windowedguis$resolve(packet.getContainerId());
        if (menu != null) MenuSession.of(player).enter(menu);
    }

    @Inject(method = "handlePlaceRecipe", at = @At("RETURN"))
    private void windowedguis$afterRecipe(ServerboundPlaceRecipePacket packet, CallbackInfo ci)
    {
        MenuSession.of(player).exit();
    }

    @Inject(method = "handleContainerSlotStateChanged",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER))
    private void windowedguis$beforeSlotState(ServerboundContainerSlotStateChangedPacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = windowedguis$resolve(packet.containerId());
        if (menu != null) MenuSession.of(player).enter(menu);
    }

    @Inject(method = "handleContainerSlotStateChanged", at = @At("RETURN"))
    private void windowedguis$afterSlotState(ServerboundContainerSlotStateChangedPacket packet, CallbackInfo ci)
    {
        MenuSession.of(player).exit();
    }

    @Inject(method = "handleContainerClose",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$beforeClose(ServerboundContainerClosePacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = MenuSession.of(player).get(packet.getContainerId());
        if (menu != null) MenuSession.of(player).enterClosing(menu);
        else if (player.containerMenu.containerId != packet.getContainerId()) ci.cancel();
    }

    @Inject(method = "handleContainerClose", at = @At("RETURN"))
    private void windowedguis$afterClose(ServerboundContainerClosePacket packet, CallbackInfo ci)
    {
        MenuSession.of(player).exit();
    }

    @Inject(method = "handlePlayerAction",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER))
    private void windowedguis$beforeAction(ServerboundPlayerActionPacket packet, CallbackInfo ci)
    {
        switch (packet.getAction())
        {
            case DROP_ITEM, DROP_ALL_ITEMS -> MenuSession.of(player).beforeHandAction(false);
            case SWAP_ITEM_WITH_OFFHAND -> MenuSession.of(player).beforeHandAction(true);
            default -> {}
        }
    }
}

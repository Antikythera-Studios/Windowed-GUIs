package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerClosePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin
{
    @Unique
    private static final String ON_MAIN_THREAD =
        "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread("
        + "Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;"
        + "Lnet/minecraft/util/thread/BlockableEventLoop;)V";

    @Shadow @Final private RecipeManager recipeManager;

    @Inject(method = "handleContainerClose",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$closeWindow(ClientboundContainerClosePacket packet, CallbackInfo ci)
    {
        if (WindowManager.handleServerClose(packet.getContainerId())) ci.cancel();
    }

    @Inject(method = "handleContainerSetSlot",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$routeSlot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci)
    {
        int id = packet.getContainerId();
        AbstractContainerMenu menu = id == 0 && !InventoryMenu.isHotbarSlot(packet.getSlot())
            ? Minecraft.getInstance().player.inventoryMenu
            : WindowManager.findInactiveMenu(id);
        if (menu == null) return;
        menu.setItem(packet.getSlot(), packet.getStateId(), packet.getItem());
        ci.cancel();
    }

    @Inject(method = "handleContainerContent",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$routeContent(ClientboundContainerSetContentPacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = WindowManager.findInactiveMenu(packet.getContainerId());
        if (menu == null) return;
        menu.initializeContents(packet.getStateId(), packet.getItems(), packet.getCarriedItem());
        ci.cancel();
    }

    @Inject(method = "handleContainerSetData",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$routeData(ClientboundContainerSetDataPacket packet, CallbackInfo ci)
    {
        AbstractContainerMenu menu = WindowManager.findInactiveMenu(packet.getContainerId());
        if (menu == null) return;
        menu.setData(packet.getId(), packet.getValue());
        ci.cancel();
    }

    @Inject(method = "handleMerchantOffers",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$routeOffers(ClientboundMerchantOffersPacket packet, CallbackInfo ci)
    {
        if (!(WindowManager.findInactiveMenu(packet.getContainerId()) instanceof MerchantMenu menu)) return;
        menu.setOffers(packet.getOffers());
        menu.setXp(packet.getVillagerXp());
        menu.setMerchantLevel(packet.getVillagerLevel());
        menu.setShowProgressBar(packet.showProgress());
        menu.setCanRestock(packet.canRestock());
        ci.cancel();
    }

    @Inject(method = "handlePlaceRecipe",
            at = @At(value = "INVOKE", target = ON_MAIN_THREAD, shift = At.Shift.AFTER), cancellable = true)
    private void windowedguis$routeGhostRecipe(ClientboundPlaceGhostRecipePacket packet, CallbackInfo ci)
    {
        AbstractContainerScreen<?> screen = WindowManager.findScreen(packet.getContainerId());
        if (screen == null) return;
        if (screen instanceof RecipeUpdateListener listener)
        {
            recipeManager.byKey(packet.getRecipe()).ifPresent(recipe ->
                listener.getRecipeBookComponent().setupGhostRecipe(recipe, screen.getMenu().slots));
        }
        ci.cancel();
    }
}

package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin
{
    @Inject(method = "useItemOn", at = @At("HEAD"))
    private void windowedguis$captureBlockInteraction(LocalPlayer player, ClientLevel level,
                                                       InteractionHand hand, BlockHitResult hit,
                                                       CallbackInfoReturnable<?> cir)
    {
        if (hit == null) return;
        net.minecraft.core.BlockPos clicked = hit.getBlockPos();

        ItemStack held = player == null ? null : player.getItemInHand(hand);
        if (held != null && !held.isEmpty()
            && held.getItem() instanceof net.minecraft.world.item.BlockItem)
        {
            net.minecraft.world.level.block.state.BlockState st = level.getBlockState(clicked);

            boolean hasMenu = st.getMenuProvider(level, clicked) != null;
            boolean hasBE = st.hasBlockEntity();
            if (!hasMenu && !hasBE)
            {
                net.minecraft.core.BlockPos placedAt = st.getMaterial().isReplaceable()
                    ? clicked
                    : clicked.relative(hit.getDirection());
                WindowManager.captureInteractionPos(placedAt);
                return;
            }
        }
        WindowManager.captureInteractionPos(clicked);
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void windowedguis$captureEntityInteract(Player player, Entity target,
                                                     InteractionHand hand,
                                                     CallbackInfoReturnable<?> cir)
    {
        if (target != null) WindowManager.captureInteractionEntity(target.getUUID());
    }

    @Inject(method = "interactAt", at = @At("HEAD"))
    private void windowedguis$captureEntityInteractAt(Player player, Entity target,
                                                       net.minecraft.world.phys.EntityHitResult hit,
                                                       InteractionHand hand,
                                                       CallbackInfoReturnable<?> cir)
    {
        if (target != null) WindowManager.captureInteractionEntity(target.getUUID());
    }

    @Inject(method = "useItem", at = @At("HEAD"))
    private void windowedguis$captureItemUse(Player player, Level level,
                                              InteractionHand hand,
                                              CallbackInfoReturnable<?> cir)
    {
        if (player == null) return;
        ItemStack stack = player.getItemInHand(hand);
        if (stack != null && !stack.isEmpty())
        {
            WindowManager.captureInteractionItem(stack.getItem());
        }
    }

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"))
    private void windowedguis$beforeMouseClick(int containerId, int slotId, int button,
                                                ClickType type, Player player, CallbackInfo ci)
    {
        try
        {
            if (player == null || player.containerMenu == null) return;

            if (player.getAbilities().instabuild)
            {
                net.minecraft.world.item.ItemStack carried = player.containerMenu.getCarried();
                me.guivnf.mods.windowedguis.net.WindowedGuisNet
                    .sendSetCarried(containerId, carried);
            }

            me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                "[WG-c-IMC] BEFORE id={} slot={} btn={} type={} activeMenu.id={} activeCarried={}",
                containerId, slotId, button, type,
                player.containerMenu.containerId,
                windowedguis$itemStr(player.containerMenu.getCarried()));
        }
        catch (Throwable ignored) {}
    }

    @Inject(method = "handleInventoryMouseClick", at = @At("RETURN"))
    private void windowedguis$afterMouseClick(int containerId, int slotId, int button,
                                               ClickType type, Player player, CallbackInfo ci)
    {
        try
        {
            if (player != null && player.containerMenu != null)
            {
                me.guivnf.mods.windowedguis.WindowedGuisMod.debug(
                    "[WG-c-IMC] AFTER id={} slot={} activeMenu.id={} activeCarried={}",
                    containerId, slotId, player.containerMenu.containerId,
                    windowedguis$itemStr(player.containerMenu.getCarried()));
                WindowManager.broadcastCarriedToAll(player.containerMenu.getCarried());
            }
        }
        catch (Throwable ignored) {}
    }

    private static String windowedguis$itemStr(net.minecraft.world.item.ItemStack s)
    {
        if (s == null || s.isEmpty()) return "EMPTY";
        return s.getCount() + "x " + McCompat.itemPath(s);
    }
}

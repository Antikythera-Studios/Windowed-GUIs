package me.guivnf.mods.windowedguis.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import me.guivnf.mods.windowedguis.client.window.LandingFlash;
import me.guivnf.mods.windowedguis.client.window.ShiftTarget;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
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
        BlockPos clicked = hit.getBlockPos();

        ItemStack held = player == null ? null : player.getItemInHand(hand);
        if (level != null && held != null && !held.isEmpty()
            && held.getItem() instanceof BlockItem)
        {
            BlockState st = level.getBlockState(clicked);

            boolean hasMenu = st.getMenuProvider(level, clicked) != null;
            boolean hasBE = st.hasBlockEntity();
            if (!hasMenu && !hasBE)
            {
                BlockPos placedAt = st.getMaterial().isReplaceable()
                    ? clicked
                    : clicked.relative(hit.getDirection());
                WindowManager.captureInteraction(placedAt.immutable());
                return;
            }
        }
        WindowManager.captureInteraction(clicked.immutable());
    }

    @Inject(method = "interact", at = @At("HEAD"))
    private void windowedguis$captureEntityInteract(Player player, Entity target,
                                                     InteractionHand hand,
                                                     CallbackInfoReturnable<?> cir)
    {
        if (target != null) WindowManager.captureInteraction(target.getUUID());
    }

    @Inject(method = "interactAt", at = @At("HEAD"))
    private void windowedguis$captureEntityInteractAt(Player player, Entity target,
                                                       EntityHitResult hit,
                                                       InteractionHand hand,
                                                       CallbackInfoReturnable<?> cir)
    {
        if (target != null) WindowManager.captureInteraction(target.getUUID());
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
            WindowManager.captureInteraction(stack.getItem());
        }
    }

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void windowedguis$beforeMouseClick(int containerId, int slotId, int button,
                                                ClickType type, Player player, CallbackInfo ci)
    {
        if (slotId == AbstractContainerMenu.SLOT_CLICKED_OUTSIDE && type != ClickType.QUICK_CRAFT
            && !WindowManager.canThrowHeldItem())
        {
            ci.cancel();
            return;
        }
        if (type == ClickType.QUICK_MOVE && WindowManager.refusesShiftClick(player.containerMenu)
            || ShiftTarget.redirect(slotId, type))
        {
            ci.cancel();
            return;
        }
        if (player.getAbilities().instabuild)
        {
            WindowedGuisNet.sendSetCarried(player.containerMenu.getCarried());
        }
        LandingFlash.beforeClick(player.containerMenu, type);
    }

    @Inject(method = "handleInventoryMouseClick", at = @At("RETURN"))
    private void windowedguis$afterMouseClick(int containerId, int slotId, int button,
                                               ClickType type, Player player, CallbackInfo ci)
    {
        LandingFlash.afterClick();
    }
}

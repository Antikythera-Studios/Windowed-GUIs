package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuLink;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin implements MenuLink
{
    @Shadow private ItemStack carried;
    @Shadow private int stateId;

    @Shadow public abstract Slot getSlot(int index);

    @Unique private AbstractContainerMenu windowedguis$owner;

    @Override
    public void windowedguis$linkTo(AbstractContainerMenu owner)
    {
        if (windowedguis$owner == owner) return;
        ItemStack own = carried;
        windowedguis$owner = owner;
        carried = ItemStack.EMPTY;
        if (!own.isEmpty() && owner.getCarried().isEmpty()) owner.setCarried(own);
    }

    @Inject(method = "getCarried", at = @At("HEAD"), cancellable = true)
    private void windowedguis$getSharedCursor(CallbackInfoReturnable<ItemStack> cir)
    {
        if (windowedguis$owner != null) cir.setReturnValue(windowedguis$owner.getCarried());
    }

    @Inject(method = "setCarried", at = @At("HEAD"), cancellable = true)
    private void windowedguis$setSharedCursor(ItemStack stack, CallbackInfo ci)
    {
        if (windowedguis$owner == null) return;
        windowedguis$owner.setCarried(stack);
        ci.cancel();
    }

    @Inject(method = "initializeContents", at = @At("TAIL"))
    private void windowedguis$initShared(int newStateId, List<ItemStack> items, ItemStack cursor, CallbackInfo ci)
    {
        if (windowedguis$owner == null) return;
        ((MenuLink) windowedguis$owner).windowedguis$setStateId(newStateId);
        carried = ItemStack.EMPTY;
        windowedguis$owner.setCarried(cursor);
    }

    @Override
    public void windowedguis$setStateId(int value)
    {
        stateId = value;
    }

    @Inject(method = "setItem", at = @At("TAIL"))
    private void windowedguis$shareStateId(int slot, int newStateId, ItemStack stack, CallbackInfo ci)
    {
        if (windowedguis$owner != null) ((MenuLink) windowedguis$owner).windowedguis$setStateId(newStateId);
    }

    @Inject(method = "getStateId", at = @At("HEAD"), cancellable = true)
    private void windowedguis$getSharedStateId(CallbackInfoReturnable<Integer> cir)
    {
        if (windowedguis$owner != null) cir.setReturnValue(windowedguis$owner.getStateId());
    }

    @Inject(method = "incrementStateId", at = @At("HEAD"), cancellable = true)
    private void windowedguis$incrementSharedStateId(CallbackInfoReturnable<Integer> cir)
    {
        if (windowedguis$owner != null) cir.setReturnValue(windowedguis$owner.incrementStateId());
    }

    @Inject(method = "setItem", at = @At("TAIL"))
    private void windowedguis$storeResult(int index, int stateId, ItemStack stack, CallbackInfo ci)
    {
        windowedguis$storeResult(getSlot(index), stack);
    }

    @Inject(method = "initializeContents", at = @At("TAIL"))
    private void windowedguis$storeResults(int stateId, List<ItemStack> items, ItemStack carried, CallbackInfo ci)
    {
        for (int i = 0; i < items.size(); i++) windowedguis$storeResult(getSlot(i), items.get(i));
    }

    @Unique
    private static void windowedguis$storeResult(Slot slot, ItemStack stack)
    {
        if (slot.container instanceof ResultContainer result && !ItemStack.matches(slot.getItem(), stack))
        {
            result.setItem(slot.getContainerSlot(), stack);
        }
    }
}

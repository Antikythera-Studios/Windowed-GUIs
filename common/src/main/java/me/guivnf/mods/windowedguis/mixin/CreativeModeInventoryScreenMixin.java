package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin
{
    @Inject(method = "slotClicked", at = @At("RETURN"))
    private void windowedguis$syncAfterCreativeClick(Slot slot, int slotId, int button,
                                                      ClickType type, CallbackInfo ci)
    {
        try
        {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (!mc.player.getAbilities().instabuild) return;

            CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
            ItemStack carried = self.getMenu().getCarried();

            WindowManager.broadcastCarriedToAll(carried);

            me.guivnf.mods.windowedguis.net.WindowedGuisNet.sendSetCarried(0, carried);

            WindowedGuisMod.debug(
                "[WG-c-CREATIVE] slotClicked broadcast carried={}",
                carried == null || carried.isEmpty() ? "EMPTY"
                    : carried.getCount() + "x "
                      + McCompat.itemPath(carried));
        }
        catch (Throwable ignored) {}
    }
}

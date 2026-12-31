package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.net.WindowedGuisNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin
{
    @Shadow private CreativeInventoryListener listener;

    @Inject(method = "slotClicked", at = @At("HEAD"))
    private void windowedguis$noticeOtherWindows(Slot slot, int slotId, int button, ContainerInput type, CallbackInfo ci)
    {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || listener == null) return;
        player.inventoryMenu.removeSlotListener(listener);
        player.inventoryMenu.broadcastChanges();
        player.inventoryMenu.addSlotListener(listener);
    }

    @Inject(method = "slotClicked", at = @At("RETURN"))
    private void windowedguis$sendCursor(Slot slot, int slotId, int button, ContainerInput type, CallbackInfo ci)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.getAbilities().instabuild) return;
        WindowedGuisNet.sendSetCarried(((CreativeModeInventoryScreen) (Object) this).getMenu().getCarried());
    }
}

package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin
{
    @Inject(method = "remove", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/InventoryMenu;removed(Lnet/minecraft/world/entity/player/Player;)V"))
    private void windowedguis$closeMenus(Entity.RemovalReason reason, CallbackInfo ci)
    {
        if ((Object) this instanceof ServerPlayer player) MenuSession.of(player).closeAll();
    }
}

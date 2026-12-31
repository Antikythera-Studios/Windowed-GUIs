package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin
{
    @Inject(method = "useItem", at = @At("HEAD"))
    private void windowedguis$beginUse(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                       CallbackInfoReturnable<InteractionResult> cir)
    {
        MenuSession.of(player).setUsingHand(hand);
    }

    @Inject(method = "useItem", at = @At("RETURN"))
    private void windowedguis$endUse(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
                                     CallbackInfoReturnable<InteractionResult> cir)
    {
        MenuSession.of(player).setUsingHand(null);
    }
}

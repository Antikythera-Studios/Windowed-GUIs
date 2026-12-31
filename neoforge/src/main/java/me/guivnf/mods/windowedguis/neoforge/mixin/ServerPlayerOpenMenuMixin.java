package me.guivnf.mods.windowedguis.neoforge.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.OptionalInt;
import java.util.function.Consumer;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerOpenMenuMixin
{
    private static final String OPEN_WITH_DATA =
        "openMenu(Lnet/minecraft/world/MenuProvider;Ljava/util/function/Consumer;)Ljava/util/OptionalInt;";

    @Inject(method = OPEN_WITH_DATA, at = @At("HEAD"), remap = false)
    private void windowedguis$beginOpenMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> data,
                                            CallbackInfoReturnable<OptionalInt> cir)
    {
        MenuSession.of((ServerPlayer) (Object) this).setOpening(true);
    }

    @Inject(method = OPEN_WITH_DATA, at = @At("RETURN"), remap = false)
    private void windowedguis$endOpenMenu(MenuProvider provider, Consumer<RegistryFriendlyByteBuf> data,
                                          CallbackInfoReturnable<OptionalInt> cir)
    {
        MenuSession.of((ServerPlayer) (Object) this).setOpening(false);
    }
}

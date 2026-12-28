package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterMixin
{
    @Shadow protected abstract boolean isOwnContainer(Player player);

    @Inject(method = "getOpenCount", at = @At("RETURN"), cancellable = true)
    private void windowedguis$countWindowViewers(Level level, BlockPos pos, CallbackInfoReturnable<Integer> cir)
    {
        if (!(level instanceof ServerLevel serverLevel)) return;
        int viewers = 0;
        for (ServerPlayer player : serverLevel.players())
        {
            if (windowedguis$isViewing(player)) viewers++;
        }
        if (viewers > cir.getReturnValue()) cir.setReturnValue(viewers);
    }

    @Unique
    private boolean windowedguis$isViewing(ServerPlayer player)
    {
        if (isOwnContainer(player)) return true;
        AbstractContainerMenu active = player.containerMenu;
        try
        {
            for (AbstractContainerMenu menu : MenuSession.of(player).menus())
            {
                player.containerMenu = menu;
                if (isOwnContainer(player)) return true;
            }
            return false;
        }
        finally
        {
            player.containerMenu = active;
        }
    }
}

package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.MenuSession;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ContainerUser;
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

import java.util.ArrayList;
import java.util.List;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterMixin
{
    @Shadow public abstract boolean isOwnContainer(Player player);

    @Inject(method = "getEntitiesWithContainerOpen", at = @At("RETURN"), cancellable = true)
    private void windowedguis$addWindowViewers(Level level, BlockPos pos, CallbackInfoReturnable<List<ContainerUser>> cir)
    {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<ContainerUser> viewers = new ArrayList<>(cir.getReturnValue());
        for (ServerPlayer player : serverLevel.players())
        {
            if (!viewers.contains(player) && windowedguis$isViewing(player)) viewers.add(player);
        }
        if (viewers.size() > cir.getReturnValue().size()) cir.setReturnValue(viewers);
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

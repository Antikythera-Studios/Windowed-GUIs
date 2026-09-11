package me.guivnf.mods.windowedguis.mixin;

import me.guivnf.mods.windowedguis.server.ServerMenuTracker;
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

import java.util.Map;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterMixin
{
    @Shadow protected abstract boolean isOwnContainer(Player player);

    @Inject(method = "getPlayersWithContainerOpen", at = @At("RETURN"), cancellable = true)
    private void windowedguis$countTrackedViewers(Level level, BlockPos pos,
                                                   CallbackInfoReturnable<java.util.List<Player>> cir)
    {
        try
        {
            if (!(level instanceof ServerLevel sl)) return;
            java.util.List<Player> vanilla = cir.getReturnValue();
            java.util.List<Player> merged = null;
            for (ServerPlayer sp : sl.players())
            {
                if (vanilla != null && vanilla.contains(sp)) continue;
                if (!windowedguis$playerViews(sp)) continue;
                if (merged == null)
                {
                    merged = new java.util.ArrayList<>(
                        vanilla == null ? java.util.List.of() : vanilla);
                }
                merged.add(sp);
            }
            if (merged != null) cir.setReturnValue(merged);
        }
        catch (Throwable ignored) {}
    }

    @Unique
    private boolean windowedguis$playerViews(ServerPlayer sp)
    {

        if (this.isOwnContainer(sp)) return true;

        Map<Integer, AbstractContainerMenu> menus = ServerMenuTracker.get(sp);
        if (menus == null || menus.isEmpty()) return false;
        AbstractContainerMenu saved = sp.containerMenu;
        try
        {
            for (AbstractContainerMenu m : menus.values())
            {
                if (m == saved) continue;
                sp.containerMenu = m;
                if (this.isOwnContainer(sp)) return true;
            }
        }
        finally
        {
            sp.containerMenu = saved;
        }
        return false;
    }
}

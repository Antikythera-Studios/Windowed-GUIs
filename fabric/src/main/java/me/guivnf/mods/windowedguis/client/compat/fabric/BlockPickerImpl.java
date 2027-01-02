package me.guivnf.mods.windowedguis.client.compat.fabric;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockPickerImpl
{
    private BlockPickerImpl() {}

    public static ItemStack pick(Player player, Level level, BlockState state, BlockPos pos)
    {
        return state.getBlock().getCloneItemStack(level, pos, state);
    }
}

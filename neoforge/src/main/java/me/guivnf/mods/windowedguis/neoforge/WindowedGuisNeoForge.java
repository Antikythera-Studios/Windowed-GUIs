package me.guivnf.mods.windowedguis.neoforge;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;

@Mod(WindowedGuisMod.MOD_ID)
public class WindowedGuisNeoForge
{
    public WindowedGuisNeoForge(IEventBus modBus, ModContainer container, Dist dist)
    {
        WindowedGuisMod.init();

        if (dist == Dist.CLIENT)
        {
            WindowedGuisMod.clientInit();
            me.guivnf.mods.windowedguis.client.window.DesktopScreen.deferWindowLayer = true;
        }
    }
}

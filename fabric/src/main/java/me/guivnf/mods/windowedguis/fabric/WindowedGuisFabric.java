package me.guivnf.mods.windowedguis.fabric;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.fabricmc.api.ModInitializer;

public class WindowedGuisFabric
        implements ModInitializer
{
    @Override
    public void onInitialize()
    {
        WindowedGuisMod.init();
    }
}

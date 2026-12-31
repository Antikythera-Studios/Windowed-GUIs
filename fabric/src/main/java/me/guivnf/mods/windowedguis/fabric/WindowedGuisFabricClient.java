package me.guivnf.mods.windowedguis.fabric;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WindowedGuisFabricClient
        implements ClientModInitializer
{
    @Override
    public void onInitializeClient()
    {
        WindowKeys.register();
        WindowedGuisMod.clientInit();
    }
}

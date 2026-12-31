package me.guivnf.mods.windowedguis.neoforge;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowKeys;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@Mod(WindowedGuisMod.MOD_ID)
public class WindowedGuisNeoForge
{
    public WindowedGuisNeoForge(IEventBus modBus, ModContainer container, Dist dist)
    {
        WindowedGuisMod.init();

        if (dist == Dist.CLIENT)
        {
            WindowKeys.all().forEach(key -> key.setKeyConflictContext(KeyConflictContext.GUI));
            WindowKeys.register();
            modBus.addListener(this::onClientSetup);
        }
    }

    private void onClientSetup(FMLClientSetupEvent event)
    {
        WindowedGuisMod.clientInit();
    }
}

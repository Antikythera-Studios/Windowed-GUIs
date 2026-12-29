package me.guivnf.mods.windowedguis.forge;

import dev.architectury.platform.forge.EventBuses;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.WindowKeys;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(WindowedGuisMod.MOD_ID)
public class WindowedGuisForge
{
    public WindowedGuisForge()
    {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        EventBuses.registerModEventBus(WindowedGuisMod.MOD_ID, modBus);
        WindowedGuisMod.init();

        if (FMLEnvironment.dist == Dist.CLIENT) {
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

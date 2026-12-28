package me.guivnf.mods.windowedguis.selftest;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;

@Mod("windowedguis_selftest")
public final class SelfTestMod
{
    @Mod.EventBusSubscriber(modid = "windowedguis_selftest", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Events
    {
        @SubscribeEvent
        public static void ready(FMLLoadCompleteEvent e)
        {
            Thread t = new Thread(new SelfTest(), "wg-selftest");
            t.setDaemon(true);
            t.start();
        }
    }
}

package me.guivnf.mods.windowedguis.compat.jei;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.DesktopScreen;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import net.minecraft.resources.ResourceLocation;

@JeiPlugin
public final class WindowedGuisJeiPlugin implements IModPlugin
{
    private static final ResourceLocation UID =
        ResourceLocation.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid()
    {
        return UID;
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration r)
    {
        r.addGuiScreenHandler(DesktopScreen.class, new DesktopScreenHandler());
        r.addGlobalGuiHandler(new WindowedGuisGlobalHandler());
    }
}

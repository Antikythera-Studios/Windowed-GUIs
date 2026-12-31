package me.guivnf.mods.windowedguis.compat.jei;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.compat.ItemLists;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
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
        r.addGlobalGuiHandler(new WindowedGuisGlobalHandler());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime)
    {
        ItemLists.setJeiShown(runtime.getIngredientListOverlay()::isListDisplayed);
        ItemLists.watchOverlay("jei", runtime.getIngredientListOverlay());
        ItemLists.watchOverlay("jei_bookmarks", runtime.getBookmarkOverlay());
    }

    @Override
    public void onRuntimeUnavailable()
    {
        ItemLists.setJeiShown(() -> false);
        ItemLists.unwatch("jei");
        ItemLists.unwatch("jei_bookmarks");
    }
}

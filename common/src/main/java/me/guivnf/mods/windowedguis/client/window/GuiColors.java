package me.guivnf.mods.windowedguis.client.window;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

enum GuiColors
{
    TEXT(0x404040),
    TEXT_DIMMED(0x707070),
    TEXT_ON_BUTTON(0xFFFFFF),
    TEXT_IN_FIELD(0xE0E0E0),
    TEXT_HINT(0x707070),
    COUNT(0xFFFFFF);

    private static final ResourceLocation FILE = new ResourceLocation(WindowedGuisMod.MOD_ID, "colors.json");
    private static final int OPAQUE = 0xFF000000;
    private static int loadedVersion = -1;

    private final int standard;
    private int current;

    GuiColors(int standard)
    {
        this.standard = standard;
    }

    int argb()
    {
        if (loadedVersion != WindowManager.textureVersion()) load();
        return current;
    }

    private static void load()
    {
        loadedVersion = WindowManager.textureVersion();
        JsonObject chosen = read();
        for (GuiColors color : values())
        {
            String name = color.name().toLowerCase(Locale.ROOT);
            color.current = OPAQUE | color.standard;
            if (!chosen.has(name)) continue;
            try
            {
                color.current = OPAQUE | Integer.decode(chosen.get(name).getAsString());
            }
            catch (RuntimeException e)
            {
                WindowedGuisMod.LOGGER.warn("Color {} in {} is not a hex color", name, FILE);
            }
        }
    }

    private static JsonObject read()
    {
        try (Reader reader = new InputStreamReader(Minecraft.getInstance().getResourceManager().getResource(FILE).getInputStream(), StandardCharsets.UTF_8))
        {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
        catch (IOException | JsonParseException | IllegalStateException e)
        {
            WindowedGuisMod.LOGGER.warn("Reading {} failed", FILE, e);
            return new JsonObject();
        }
    }
}

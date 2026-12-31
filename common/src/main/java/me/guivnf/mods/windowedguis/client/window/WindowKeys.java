package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class WindowKeys
{
    private static final String CATEGORY = "key.categories.windowedguis";

    static final KeyMapping SEARCH = key("search", GLFW.GLFW_KEY_H);
    static final KeyMapping TIDY = key("tidy", GLFW.GLFW_KEY_Y);
    static final KeyMapping PEEK = key("peek", GLFW.GLFW_KEY_Z);
    static final KeyMapping DEPOSIT = key("deposit", GLFW.GLFW_KEY_G);
    static final KeyMapping RESTOCK = key("restock", GLFW.GLFW_KEY_J);

    private WindowKeys() {}

    private static KeyMapping key(String name, int standard)
    {
        return new KeyMapping("key.windowedguis." + name, InputConstants.Type.KEYSYM, standard, CATEGORY);
    }

    public static List<KeyMapping> all()
    {
        return List.of(SEARCH, TIDY, PEEK, DEPOSIT, RESTOCK);
    }

    public static boolean isOwn(KeyMapping key)
    {
        return CATEGORY.equals(key.getCategory());
    }

    public static void register()
    {
        all().forEach(KeyMappingRegistry::register);
    }

    static Component describe(KeyMapping key)
    {
        Component name = Component.translatable(key.getName());
        return key.isUnbound() ? name : Component.translatable("windowedguis.key_hint", name, key.getTranslatedKeyMessage());
    }
}

package me.guivnf.mods.windowedguis.config;

import dev.architectury.platform.Mod;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.client.window.Window;
import me.guivnf.mods.windowedguis.client.window.WindowManager;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public final class DebugInfo
{
    private DebugInfo() {}

    public static String collect()
    {
        Minecraft mc = Minecraft.getInstance();
        List<Mod> mods = Platform.getMods().stream().sorted(Comparator.comparing(Mod::getModId)).toList();
        StringBuilder text = new StringBuilder();
        text.append("Windowed GUIs ").append(Platform.getMod(WindowedGuisMod.MOD_ID).getVersion()).append('\n');
        text.append("Minecraft ").append(SharedConstants.getCurrentVersion().name())
            .append(Platform.isNeoForge() ? ", NeoForge " + versionOf("neoforge") : ", Fabric Loader " + versionOf("fabricloader")).append('\n');
        text.append("Screen ").append(mc.getWindow().getWidth()).append('x').append(mc.getWindow().getHeight())
            .append(", GUI scale ").append(mc.getWindow().getGuiScale()).append('\n');
        text.append("Resource packs: ").append(String.join(", ", mc.getResourcePackRepository().getSelectedIds())).append("\n\n");
        text.append("Open windows:\n");
        for (Window window : WindowManager.getAllOpenWindows())
        {
            text.append("- ").append(window.getTabs().stream().map(tab -> tab.child.getClass().getName() + " / "
                + tab.child.getMenu().getClass().getName()).collect(Collectors.joining(" + ")))
                .append(window.isMinimized() ? " (minimized)" : "").append('\n');
        }
        text.append("\nSettings:\n").append(settings()).append("\n\n");
        text.append("Blocked screens: ").append(ScreenBlacklist.getSeen().stream().filter(entry -> entry.blacklisted)
            .map(entry -> entry.fqcn).collect(Collectors.joining(", "))).append("\n\n");
        text.append(mods.size()).append(" mods:\n");
        for (Mod mod : mods) text.append(mod.getModId()).append(' ').append(mod.getVersion()).append('\n');
        return text.toString();
    }

    private static String versionOf(String mod)
    {
        return Platform.isModLoaded(mod) ? Platform.getMod(mod).getVersion() : "unknown";
    }

    private static String settings()
    {
        try
        {
            return Files.readString(WindowedGuisConfig.file());
        }
        catch (IOException e)
        {
            return "unreadable";
        }
    }
}

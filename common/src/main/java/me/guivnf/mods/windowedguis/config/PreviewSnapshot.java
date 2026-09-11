package me.guivnf.mods.windowedguis.config;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.architectury.platform.Platform;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PreviewSnapshot
{
    private PreviewSnapshot() {}

    public static Path dir()
    {
        return Platform.getConfigFolder().resolve("windowed-guis").resolve("previews");
    }

    public static Path pathFor(String fqcn)
    {
        return dir().resolve(sanitize(fqcn) + ".png");
    }

    public static boolean exists(String fqcn)
    {
        return Files.exists(pathFor(fqcn));
    }

    public static void captureIfMissing(Class<?> screenClass,
                                         int guiX, int guiY,
                                         int guiW, int guiH)
    {
        if (screenClass == null || guiW <= 0 || guiH <= 0) return;
        String fqcn = screenClass.getName();
        if (exists(fqcn)) return;
        capture(fqcn, guiX, guiY, guiW, guiH);
    }

    public static void recapture(Class<?> screenClass,
                                  int guiX, int guiY,
                                  int guiW, int guiH)
    {
        if (screenClass == null || guiW <= 0 || guiH <= 0) return;
        capture(screenClass.getName(), guiX, guiY, guiW, guiH);
    }

    private static void capture(String fqcn, int guiX, int guiY, int guiW, int guiH)
    {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getMainRenderTarget() == null) return;
        NativeImage full = null;
        NativeImage crop = null;
        try
        {

            RenderSystem.assertOnRenderThreadOrInit();
            full = Screenshot.takeScreenshot(mc.getMainRenderTarget());
            double scale = mc.getWindow().getGuiScale();
            int fbX = (int) Math.floor(guiX * scale);
            int fbY = (int) Math.floor(guiY * scale);
            int fbW = (int) Math.floor(guiW * scale);
            int fbH = (int) Math.floor(guiH * scale);

            if (fbX < 0) { fbW += fbX; fbX = 0; }
            if (fbY < 0) { fbH += fbY; fbY = 0; }
            if (fbX + fbW > full.getWidth()) fbW = full.getWidth() - fbX;
            if (fbY + fbH > full.getHeight()) fbH = full.getHeight() - fbY;
            if (fbW <= 0 || fbH <= 0) return;

            crop = new NativeImage(NativeImage.Format.RGBA, fbW, fbH, false);
            for (int yi = 0; yi < fbH; yi++)
            {
                for (int xi = 0; xi < fbW; xi++)
                {
                    crop.setPixelRGBA(xi, yi, full.getPixelRGBA(fbX + xi, fbY + yi));
                }
            }
            Path out = pathFor(fqcn);
            Files.createDirectories(out.getParent());
            crop.writeToFile(out);
            WindowedGuisMod.debug("[WG] preview saved for {} -> {}", fqcn, out);
        }
        catch (IOException ioe)
        {
            WindowedGuisMod.LOGGER.warn("[WG] preview write failed for {}", fqcn, ioe);
        }
        catch (Throwable t)
        {
            WindowedGuisMod.LOGGER.warn("[WG] preview capture failed for {}", fqcn, t);
        }
        finally
        {
            if (crop != null) crop.close();
            if (full != null) full.close();
        }
    }

    private static String sanitize(String fqcn)
    {
        StringBuilder b = new StringBuilder(fqcn.length());
        for (int i = 0; i < fqcn.length(); i++)
        {
            char c = fqcn.charAt(i);
            boolean ok = (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')
                      || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-';
            b.append(ok ? c : '_');
        }
        return b.toString();
    }
}

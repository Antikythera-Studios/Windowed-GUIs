package me.guivnf.mods.windowedguis.client.window;

import me.guivnf.mods.windowedguis.compat.McCompat;

import net.minecraft.network.chat.Component;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.config.PreviewSnapshot;
import me.guivnf.mods.windowedguis.config.ScreenBlacklist;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ScreenBlacklistScreen extends Screen
{
    private final Screen parent;

    private static final int ROW_H        = 80;
    private static final int ROW_PAD_X    = 8;
    private static final int THUMB_W      = 96;
    private static final int THUMB_H      = 72;
    private static final int LIST_TOP     = 36;
    private static final int LIST_BOT_PAD = 40;

    private int scrollY;
    private int maxScrollY;
    private final List<Row> rows = new ArrayList<>();

    public ScreenBlacklistScreen(Screen parent)
    {
        super(Component.literal("Screen Blacklist"));
        this.parent = parent;
    }

    @Override
    protected void init()
    {
        rows.clear();
        for (ScreenBlacklist.Entry e : ScreenBlacklist.getSeen())
        {
            rows.add(new Row(e));
        }

        addRenderableWidget(McCompat.button(
            width / 2 - 50, height - 26, 100, 20,
            Component.literal("Done"),
            b -> onClose()));

        recomputeScrollLimit();
    }

    private void recomputeScrollLimit()
    {
        int listH = height - LIST_TOP - LIST_BOT_PAD;
        int totalH = rows.size() * ROW_H;
        maxScrollY = Math.max(0, totalH - listH);
        if (scrollY > maxScrollY) scrollY = maxScrollY;
        if (scrollY < 0) scrollY = 0;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dy)
    {
        scrollY -= (int) (dy * 24);
        recomputeScrollLimit();
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button)
    {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        int listTop = LIST_TOP;
        int listBot = height - LIST_BOT_PAD;
        if (my < listTop || my >= listBot) return false;

        int relY = (int) my - listTop + scrollY;
        int idx = relY / ROW_H;
        if (idx < 0 || idx >= rows.size()) return false;

        Row r = rows.get(idx);
        int rowY = listTop + idx * ROW_H - scrollY;

        if (hitCheckbox(mx, my, rowY))
        {
            r.toggleBlacklist();
            return true;
        }

        if (r.hasThumb() && hitRecapture(mx, my, rowY))
        {

            r.dropPreview();
            return true;
        }
        return false;
    }

    private int checkboxX() { return width - ROW_PAD_X - 80 - 20; }
    private int checkboxSize() { return 14; }
    private int recaptureBtnX() { return width - ROW_PAD_X - 70; }
    private int recaptureBtnW() { return 70; }
    private int recaptureBtnH() { return 18; }

    private boolean hitCheckbox(double mx, double my, int rowY)
    {
        int cx = checkboxX();
        int cy = rowY + (ROW_H - checkboxSize()) / 2;
        return mx >= cx && mx < cx + checkboxSize()
            && my >= cy && my < cy + checkboxSize();
    }

    private boolean hitRecapture(double mx, double my, int rowY)
    {
        int bx = recaptureBtnX();
        int by = rowY + (ROW_H - recaptureBtnH()) / 2 + 22;
        return mx >= bx && mx < bx + recaptureBtnW()
            && my >= by && my < by + recaptureBtnH();
    }

    @Override
    public void render(PoseStack ps, int mouseX, int mouseY, float partial)
    {
        renderBackground(ps);
        drawCenteredString(ps, font, title, width / 2, 12, 0xFFFFFFFF);
        drawCenteredString(ps, font,
            Component.literal(rows.size() + " known screens - toggle to keep windowing off"),
            width / 2, 24, 0xFFAAAAAA);

        int listTop = LIST_TOP;
        int listBot = height - LIST_BOT_PAD;

        renderRowsClipped(ps, mouseX, mouseY, listTop, listBot);

        GuiComponent.fill(ps, 0, listTop - 1, width, listTop, 0xFF202028);
        GuiComponent.fill(ps, 0, listBot, width, listBot + 1, 0xFF202028);

        if (maxScrollY > 0)
        {
            int barX = width - 4;
            int trackTop = listTop;
            int trackBot = listBot;
            int trackH = trackBot - trackTop;
            int thumbH = Math.max(20, trackH * (trackH) / (trackH + maxScrollY));
            int thumbY = trackTop + (trackH - thumbH) * scrollY / maxScrollY;
            GuiComponent.fill(ps, barX, trackTop, barX + 3, trackBot, 0xFF202028);
            GuiComponent.fill(ps, barX, thumbY, barX + 3, thumbY + thumbH, 0xFF808088);
        }

        super.render(ps, mouseX, mouseY, partial);

        if (mouseY >= listTop && mouseY < listBot)
        {
            int idx = (mouseY - listTop + scrollY) / ROW_H;
            if (idx >= 0 && idx < rows.size())
            {
                Row r = rows.get(idx);
                renderTooltip(ps, Component.literal(r.entry.fqcn), mouseX, mouseY);
            }
        }
    }

    private void renderRowsClipped(PoseStack ps, int mouseX, int mouseY, int listTop, int listBot)
    {
        for (int i = 0; i < rows.size(); i++)
        {
            int rowY = listTop + i * ROW_H - scrollY;
            if (rowY + ROW_H <= listTop) continue;
            if (rowY >= listBot) break;
            renderRow(ps, rows.get(i), rowY, mouseX, mouseY);
        }
    }

    private void renderRow(PoseStack ps, Row r, int rowY, int mouseX, int mouseY)
    {

        int band = (r.entry.blacklisted ? 0x40CC4040 : 0x20FFFFFF);
        GuiComponent.fill(ps, 0, rowY, width, rowY + ROW_H, band);

        int tx = ROW_PAD_X;
        int ty = rowY + (ROW_H - THUMB_H) / 2;
        renderThumb(ps, r, tx, ty);

        int textX = tx + THUMB_W + 10;
        font.draw(ps, r.entry.label, textX, rowY + 18, 0xFFFFFFFF);
        font.draw(ps, shortPkg(r.entry.fqcn), textX, rowY + 32, 0xFFAAAAAA);
        if (r.entry.blacklisted)
        {
            font.draw(ps, "windowing off", textX, rowY + 48, 0xFFFF8080);
        }
        else
        {
            font.draw(ps, "windowed (default)", textX, rowY + 48, 0xFF80FF80);
        }

        int cx = checkboxX();
        int cy = rowY + (ROW_H - checkboxSize()) / 2;
        boolean cbHover = mouseX >= cx && mouseX < cx + checkboxSize()
                       && mouseY >= cy && mouseY < cy + checkboxSize();
        GuiComponent.fill(ps, cx, cy, cx + checkboxSize(), cy + checkboxSize(),
            cbHover ? 0xFF505060 : 0xFF303038);
        GuiComponent.fill(ps, cx, cy, cx + checkboxSize(), cy + 1, 0xFF707080);
        GuiComponent.fill(ps, cx, cy + checkboxSize() - 1, cx + checkboxSize(), cy + checkboxSize(), 0xFF707080);
        GuiComponent.fill(ps, cx, cy, cx + 1, cy + checkboxSize(), 0xFF707080);
        GuiComponent.fill(ps, cx + checkboxSize() - 1, cy, cx + checkboxSize(), cy + checkboxSize(), 0xFF707080);
        if (r.entry.blacklisted)
        {
            GuiComponent.fill(ps, cx + 3, cy + 3, cx + checkboxSize() - 3, cy + checkboxSize() - 3, 0xFFFF6060);
        }
        font.draw(ps, "block", cx + checkboxSize() + 4, cy + 3, 0xFFCCCCCC);

        if (r.hasThumb())
        {
            int bx = recaptureBtnX();
            int by = rowY + (ROW_H - recaptureBtnH()) / 2 + 22;
            boolean bHover = mouseX >= bx && mouseX < bx + recaptureBtnW()
                          && mouseY >= by && mouseY < by + recaptureBtnH();
            GuiComponent.fill(ps, bx, by, bx + recaptureBtnW(), by + recaptureBtnH(),
                bHover ? 0xFF505060 : 0xFF303038);
            String label = "Recapture";
            int lw = font.width(label);
            font.draw(ps, label,
                bx + (recaptureBtnW() - lw) / 2, by + (recaptureBtnH() - 8) / 2,
                0xFFFFFFFF);
        }
    }

    private void renderThumb(PoseStack ps, Row r, int x, int y)
    {

        GuiComponent.fill(ps, x - 1, y - 1, x + THUMB_W + 1, y + THUMB_H + 1, 0xFF000000);
        GuiComponent.fill(ps, x, y, x + THUMB_W, y + THUMB_H, 0xFF1A1A22);

        ResourceLocation tex = r.getOrLoadThumb();
        if (tex == null)
        {

            String s = "no preview";
            int sw = font.width(s);
            font.draw(ps, s, x + (THUMB_W - sw) / 2, y + (THUMB_H - 8) / 2, 0xFF888888);
            String s2 = "open it once";
            int s2w = font.width(s2);
            font.draw(ps, s2, x + (THUMB_W - s2w) / 2, y + (THUMB_H - 8) / 2 + 12, 0xFF555555);
            return;
        }

        int iw = r.thumbW, ih = r.thumbH;
        if (iw <= 0 || ih <= 0) return;
        float sx = (float) THUMB_W / iw;
        float sy = (float) THUMB_H / ih;
        float s = Math.min(sx, sy);
        int dw = Math.max(1, Math.round(iw * s));
        int dh = Math.max(1, Math.round(ih * s));
        int dx = x + (THUMB_W - dw) / 2;
        int dy = y + (THUMB_H - dh) / 2;
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.enableBlend();
        GuiComponent.blit(ps, dx, dy, 0, 0, dw, dh, dw, dh);
        RenderSystem.disableBlend();
    }

    private static String shortPkg(String fqcn)
    {
        int dot = fqcn.lastIndexOf('.');
        if (dot < 0) return "";
        String pkg = fqcn.substring(0, dot);

        if (pkg.length() <= 36) return pkg;
        return pkg.substring(0, 33) + "...";
    }

    @Override
    public void onClose()
    {
        if (minecraft != null) minecraft.setScreen(parent);
        else if (minecraft != null) minecraft.setScreen(null);
    }

    private static final java.util.Map<String, ResourceLocation> ROW_THUMBS = new java.util.HashMap<>();
    private static final java.util.Map<String, int[]> ROW_THUMB_DIMS = new java.util.HashMap<>();

    private final class Row
    {
        ScreenBlacklist.Entry entry;
        int thumbW;
        int thumbH;
        boolean thumbLoadAttempted;

        Row(ScreenBlacklist.Entry e) { this.entry = e; }

        void toggleBlacklist()
        {
            ScreenBlacklist.setBlacklisted(entry.fqcn, !entry.blacklisted);
            entry = new ScreenBlacklist.Entry(entry.fqcn, entry.label, !entry.blacklisted);
        }

        boolean hasThumb()
        {
            return PreviewSnapshot.exists(entry.fqcn);
        }

        void dropPreview()
        {
            Path p = PreviewSnapshot.pathFor(entry.fqcn);
            try { Files.deleteIfExists(p); } catch (Exception ignored) {}
            ResourceLocation rl = ROW_THUMBS.remove(entry.fqcn);
            if (rl != null && minecraft != null)
            {
                try { minecraft.getTextureManager().release(rl); }
                catch (Throwable ignored) {}
            }
            ROW_THUMB_DIMS.remove(entry.fqcn);
            thumbLoadAttempted = false;
        }

        ResourceLocation getOrLoadThumb()
        {
            ResourceLocation cached = ROW_THUMBS.get(entry.fqcn);
            if (cached != null)
            {
                int[] dims = ROW_THUMB_DIMS.get(entry.fqcn);
                if (dims != null) { thumbW = dims[0]; thumbH = dims[1]; }
                return cached;
            }
            if (thumbLoadAttempted) return null;
            thumbLoadAttempted = true;
            Path p = PreviewSnapshot.pathFor(entry.fqcn);
            if (!Files.exists(p)) return null;
            try (InputStream in = Files.newInputStream(p))
            {
                NativeImage img = NativeImage.read(in);
                DynamicTexture tex = new DynamicTexture(img);
                ResourceLocation rl = minecraft.getTextureManager().register(
                    "windowedguis_preview/" + safeKey(entry.fqcn), tex);
                ROW_THUMBS.put(entry.fqcn, rl);
                ROW_THUMB_DIMS.put(entry.fqcn, new int[]{img.getWidth(), img.getHeight()});
                thumbW = img.getWidth();
                thumbH = img.getHeight();
                return rl;
            }
            catch (Throwable t)
            {
                WindowedGuisMod.LOGGER.warn("[WG] thumb load failed for {}", entry.fqcn, t);
                return null;
            }
        }

        private String safeKey(String s)
        {
            StringBuilder b = new StringBuilder(s.length());
            for (int i = 0; i < s.length(); i++)
            {
                char c = s.charAt(i);
                boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')
                          || c == '_' || c == '/';
                b.append(ok ? c : '_');
            }
            return b.toString();
        }
    }
}

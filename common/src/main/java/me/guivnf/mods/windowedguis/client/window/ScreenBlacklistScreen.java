package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.platform.NativeImage;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import me.guivnf.mods.windowedguis.compat.McCompat;
import me.guivnf.mods.windowedguis.config.PreviewSnapshot;
import me.guivnf.mods.windowedguis.config.ScreenBlacklist;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScreenBlacklistScreen extends Screen
{
    private final Screen parent;

    private static final int ROW_H        = 80;
    private static final int ROW_PAD_X    = 8;
    private static final int THUMB_W      = 96;
    private static final int THUMB_H      = 72;
    private static final int LIST_TOP     = 36;
    private static final int LIST_BOT_PAD = 40;
    private static final int SCROLLBAR_W  = 6;

    private int scrollY;
    private int maxScrollY;
    private final List<Row> rows = new ArrayList<>();

    public ScreenBlacklistScreen(Screen parent)
    {
        super(text("title"));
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
            CommonComponents.GUI_DONE,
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
    public boolean mouseScrolled(double mx, double my, double dx, double dy)
    {
        scrollY -= (int) (dy * 24);
        recomputeScrollLimit();
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)
    {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        if (super.mouseClicked(event, doubleClick)) return true;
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
    public void extractRenderState(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        gg.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        gg.centeredText(font,
            Component.translatable("windowedguis.blacklist.known", rows.size()),
            width / 2, 24, 0xFFAAAAAA);

        int listTop = LIST_TOP;
        int listBot = height - LIST_BOT_PAD;

        renderRowsClipped(gg, mouseX, mouseY, listTop, listBot);

        if (maxScrollY > 0)
        {
            int barX = width - SCROLLBAR_W;
            int trackTop = listTop;
            int trackH = listBot - trackTop;
            int thumbH = Math.max(20, trackH * (trackH) / (trackH + maxScrollY));
            int thumbY = trackTop + (trackH - thumbH) * scrollY / maxScrollY;
            Sprite.SCROLLBAR.draw(gg, new Area(barX, trackTop, SCROLLBAR_W, trackH), 0);
            Sprite.SCROLLBAR.draw(gg, new Area(barX, thumbY, SCROLLBAR_W, thumbH), 1);
        }

        super.extractRenderState(gg, mouseX, mouseY, partial);

        if (mouseY >= listTop && mouseY < listBot)
        {
            int idx = (mouseY - listTop + scrollY) / ROW_H;
            if (idx >= 0 && idx < rows.size())
            {
                Row r = rows.get(idx);
                gg.setTooltipForNextFrame(font, Component.literal(r.entry.fqcn), mouseX, mouseY);
            }
        }
    }

    private void renderRowsClipped(GuiGraphicsExtractor gg, int mouseX, int mouseY, int listTop, int listBot)
    {
        gg.enableScissor(0, listTop, width, listBot);
        for (int i = 0; i < rows.size(); i++)
        {
            int rowY = listTop + i * ROW_H - scrollY;
            if (rowY + ROW_H <= listTop) continue;
            if (rowY >= listBot) break;
            renderRow(gg, rows.get(i), rowY, mouseX, mouseY);
        }
        gg.disableScissor();
    }

    private void renderRow(GuiGraphicsExtractor gg, Row r, int rowY, int mouseX, int mouseY)
    {
        Sprite.BLACKLIST_ROW.draw(gg, new Area(0, rowY, width, ROW_H), r.entry.blacklisted ? 1 : 0);

        int tx = ROW_PAD_X;
        int ty = rowY + (ROW_H - THUMB_H) / 2;
        renderThumb(gg, r, tx, ty);

        int textX = tx + THUMB_W + 10;
        gg.text(font, r.entry.label, textX, rowY + 18, 0xFFFFFFFF, false);
        gg.text(font, shortPkg(r.entry.fqcn), textX, rowY + 32, 0xFFAAAAAA, false);
        if (r.entry.blacklisted)
        {
            gg.text(font, text("off"), textX, rowY + 48, 0xFFFF8080, false);
        }
        else
        {
            gg.text(font, text("on"), textX, rowY + 48, 0xFF80FF80, false);
        }

        int cx = checkboxX();
        int cy = rowY + (ROW_H - checkboxSize()) / 2;
        boolean cbHover = mouseX >= cx && mouseX < cx + checkboxSize()
                       && mouseY >= cy && mouseY < cy + checkboxSize();
        Sprite.CHECKBOX.draw(gg, cx, cy, r.entry.blacklisted ? 1 : 0, cbHover ? 1 : 0);
        gg.text(font, text("block"), cx + checkboxSize() + 4, cy + 3, 0xFFCCCCCC, false);

        if (r.hasThumb())
        {
            int bx = recaptureBtnX();
            int by = rowY + (ROW_H - recaptureBtnH()) / 2 + 22;
            boolean bHover = mouseX >= bx && mouseX < bx + recaptureBtnW()
                          && mouseY >= by && mouseY < by + recaptureBtnH();
            Sprite.BUTTON.draw(gg, new Area(bx, by, recaptureBtnW(), recaptureBtnH()), bHover ? 2 : 1);
            Component label = text("recapture");
            int lw = font.width(label);
            gg.text(font, label, bx + (recaptureBtnW() - lw) / 2, by + (recaptureBtnH() - 8) / 2, 0xFFFFFFFF, false);
        }
    }

    private void renderThumb(GuiGraphicsExtractor gg, Row r, int x, int y)
    {
        Sprite.TEXT_FIELD.draw(gg, new Area(x - 1, y - 1, THUMB_W + 2, THUMB_H + 2));

        Identifier tex = r.getOrLoadThumb();
        if (tex == null)
        {
            Component s = text("no_preview");
            int sw = font.width(s);
            gg.text(font, s, x + (THUMB_W - sw) / 2, y + (THUMB_H - 8) / 2, 0xFF888888, false);
            Component s2 = text("open_once");
            int s2w = font.width(s2);
            gg.text(font, s2, x + (THUMB_W - s2w) / 2, y + (THUMB_H - 8) / 2 + 12, 0xFF555555, false);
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
        gg.blit(RenderPipelines.GUI_TEXTURED, tex, dx, dy, 0, 0, dw, dh, dw, dh);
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
        minecraft.setScreen(parent);
    }

    private static Component text(String name)
    {
        return Component.translatable("windowedguis.blacklist." + name);
    }

    private static final Map<String, Identifier> ROW_THUMBS = new HashMap<>();
    private static final Map<String, int[]> ROW_THUMB_DIMS = new HashMap<>();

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
            try
            {
                Files.deleteIfExists(p);
            }
            catch (IOException e)
            {
                WindowedGuisMod.LOGGER.warn("[WG] could not delete preview {}", p, e);
            }
            Identifier rl = ROW_THUMBS.remove(entry.fqcn);
            if (rl != null) minecraft.getTextureManager().release(rl);
            ROW_THUMB_DIMS.remove(entry.fqcn);
            thumbLoadAttempted = false;
        }

        Identifier getOrLoadThumb()
        {
            Identifier cached = ROW_THUMBS.get(entry.fqcn);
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
                Identifier rl = Identifier.fromNamespaceAndPath(WindowedGuisMod.MOD_ID, "preview/" + safeKey(entry.fqcn));
                DynamicTexture tex = new DynamicTexture(rl::toString, img);
                minecraft.getTextureManager().register(rl, tex);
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

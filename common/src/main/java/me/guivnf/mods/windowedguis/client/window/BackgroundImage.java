package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

final class BackgroundImage
{
    private static final float NEAR = 1000.0f;
    private static final float FAR = 21000.0f;
    private static final float DEPTH = -11000.0f;
    private static final int MAX_OPAQUE = 128;
    private static final int MIN_OPAQUE = 8;
    private static final int SIDE = 24;
    private static final int BESIDE = 4;
    private static final int CORNER = 4;
    private static final int PART_WIDTH = 12;
    private static final int VISIBLE_DIFFERENCE = 24;

    private final int width;
    private final int height;
    private final int[] pixels;
    private final int opaque;
    private final int firstColumn;
    private final int lastColumn;

    private BackgroundImage(int width, int height, int[] pixels, boolean wider)
    {
        this.width = width;
        this.height = height;
        this.pixels = pixels;
        this.opaque = opaqueFrom(pixels);
        this.firstColumn = wider ? -SIDE : 0;
        this.lastColumn = wider ? width + SIDE : width;
    }

    static BackgroundImage capture(AbstractContainerScreen<?> screen, int width, int height, boolean wider,
                                   Consumer<GuiGraphics> drawing)
    {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics gg = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        RenderTarget target = new TextureTarget(width + 2 * SIDE, height, true, Minecraft.ON_OSX);
        PoseStack modelView = RenderSystem.getModelViewStack();
        RenderSystem.backupProjectionMatrix();
        modelView.pushPose();
        WindowManager.beginRender(0.0, 0.0, 1f);
        RenderSystem.disableBlend();
        WindowScissor.suspend();
        try
        {
            target.setClearColor(0f, 0f, 0f, 0f);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(0f, target.width, height, 0f, NEAR, FAR), VertexSorting.ORTHOGRAPHIC_Z);
            modelView.setIdentity();
            modelView.translate(SIDE, 0.0, DEPTH);
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            drawing.accept(gg);
            gg.flush();
            return read(target, wider);
        }
        catch (RuntimeException e)
        {
            WindowedGuisMod.LOGGER.warn("Reading the background of {} failed", screen.getClass().getName(), e);
            return null;
        }
        finally
        {
            WindowManager.endRender();
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            target.destroyBuffers();
            mc.getMainRenderTarget().bindWrite(true);
        }
    }

    private static BackgroundImage read(RenderTarget target, boolean wider)
    {
        int width = target.width;
        int height = target.height;
        int[] pixels = new int[width * height];
        try (NativeImage image = new NativeImage(width, height, false))
        {
            RenderSystem.bindTexture(target.getColorTextureId());
            image.downloadTexture(0, false);
            for (int y = 0; y < height; y++)
            {
                for (int x = 0; x < width; x++) pixels[y * width + x] = image.getPixelRGBA(x, height - 1 - y);
            }
        }
        return new BackgroundImage(width - 2 * SIDE, height, pixels, wider);
    }

    private static int opaqueFrom(int[] pixels)
    {
        int[] visible = Arrays.stream(pixels).map(pixel -> pixel >>> 24).filter(alpha -> alpha >= MIN_OPAQUE).sorted().toArray();
        int usual = visible.length == 0 ? 0 : visible[visible.length / 2];
        return Math.max(MIN_OPAQUE, Math.min(MAX_OPAQUE, usual / 2));
    }

    private int pixel(int x, int y)
    {
        return pixels[y * (width + 2 * SIDE) + SIDE + x];
    }

    private boolean isOpaque(int x, int y)
    {
        return pixel(x, y) >>> 24 >= opaque;
    }

    Span spanAt(int row, int from, int to)
    {
        if (row < 0 || row >= height) return null;
        int start = Math.max(firstColumn, from);
        int end = Math.min(lastColumn, to);
        while (start < end && !isOpaque(start, row)) start++;
        while (end > start && !isOpaque(end - 1, row)) end--;
        if (start == end) return null;
        while (start > firstColumn && isOpaque(start - 1, row)) start--;
        while (end < lastColumn && isOpaque(end, row)) end++;
        return new Span(start, end);
    }

    Span frameAt(int row, int from, int to)
    {
        Span span = spanAt(row, from, to);
        if (span != null && span.start() < from && span.end() > to) return span;
        Span outline = outlineAt(row, from, to);
        return outline == null ? span : outline;
    }

    private Span outlineAt(int row, int from, int to)
    {
        Span left = spanAt(row, firstColumn, from);
        Span right = spanAt(row, to, lastColumn);
        if (left == null || right == null) return null;
        for (int below = height - 1; below > row; below--)
        {
            Span closing = spanAt(below, from, to);
            if (closing != null && closing.start() <= left.start() + CORNER && closing.end() >= right.end() - CORNER)
            {
                return new Span(left.start(), right.end());
            }
        }
        return null;
    }

    boolean isAttached(int x, int y, int partWidth, int partHeight, int from, int to)
    {
        for (int row = Math.max(0, y); row < Math.min(height, y + partHeight); row++)
        {
            Span span = spanAt(row, from, to);
            if (span != null && x < span.end() && x + partWidth > span.start()) return true;
        }
        return false;
    }

    boolean isSeeThrough(int from, int to, int firstRow, int endRow)
    {
        for (int row = Math.max(0, firstRow); row < Math.min(height, endRow); row++)
        {
            for (int x = Math.max(0, from); x < Math.min(width, to); x++)
            {
                if (pixel(x, row) >>> 24 != 0xFF) return true;
            }
        }
        return false;
    }

    boolean hasContent(int from, int to, int firstRow)
    {
        for (int row = firstRow; row < height; row++)
        {
            for (int x = Math.max(-SIDE, from); x < Math.min(width + SIDE, to); x++)
            {
                if (isOpaque(x, row)) return true;
            }
        }
        return false;
    }

    boolean isBlankBetween(int fromRow, int toRow, int from, int to, int blankRow)
    {
        for (int row = fromRow; row < toRow; row++)
        {
            for (int x = from; x < to; x++)
            {
                if (distance(pixel(x, row), pixel(x, blankRow)) > VISIBLE_DIFFERENCE) return false;
            }
        }
        return true;
    }

    List<Rect2i> partsAcross(BackgroundImage background, int row, int lowest)
    {
        List<Rect2i> parts = new ArrayList<>();
        int start = 0;
        for (int x = 0; x <= width; x++)
        {
            if (x < width && covers(background, x, row - 1) && covers(background, x, row)) continue;
            if (x - start >= PART_WIDTH) parts.add(partAt(background, start, x, row, lowest));
            start = x + 1;
        }
        return parts;
    }

    Rect2i areaDrawnOver(BackgroundImage background, int fromRow, int toRow)
    {
        int left = width;
        int right = 0;
        int top = toRow;
        int bottom = fromRow;
        for (int row = Math.max(0, fromRow); row < toRow; row++)
        {
            for (int x = 0; x < width; x++)
            {
                if (!covers(background, x, row)) continue;
                left = Math.min(left, x);
                right = Math.max(right, x + 1);
                top = Math.min(top, row);
                bottom = row + 1;
            }
        }
        return new Rect2i(left, top, Math.max(0, right - left), Math.max(0, bottom - top));
    }

    private Rect2i partAt(BackgroundImage background, int start, int end, int row, int lowest)
    {
        int bottom = row + 1;
        while (bottom < lowest && coversMost(background, start, end, bottom)) bottom++;
        return new Rect2i(start, row - 1, end - start, bottom - row + 1);
    }

    private boolean coversMost(BackgroundImage background, int start, int end, int row)
    {
        int covered = 0;
        for (int x = start; x < end; x++) if (covers(background, x, row)) covered++;
        return covered * 2 > end - start;
    }

    private boolean covers(BackgroundImage background, int x, int row)
    {
        return distance(pixel(x, row), background.pixel(x, row)) > VISIBLE_DIFFERENCE;
    }

    int neighbourEnd(int row)
    {
        return Math.max(columnEnd(-BESIDE, row), columnEnd(width - 1 + BESIDE, row));
    }

    private int columnEnd(int x, int row)
    {
        int end = row;
        while (end < height && isOpaque(x, end)) end++;
        return end;
    }

    Span coveredBy(int row, int from, int to)
    {
        Span span = frameAt(row, from, to);
        return span != null && span.start() <= from && span.end() >= to ? new Span(from, to) : null;
    }

    double difference(int row, Span span, int otherRow, Span other)
    {
        int length = Math.min(span.width(), other.width());
        long total = 0;
        for (int i = 0; i < length; i++)
        {
            boolean leftHalf = i < length / 2;
            int x = leftHalf ? span.start() + i : span.end() - length + i;
            int otherX = leftHalf ? other.start() + i : other.end() - length + i;
            total += distance(pixel(x, row), pixel(otherX, otherRow));
        }
        return total / (double) length;
    }

    private static int distance(int a, int b)
    {
        int sum = 0;
        for (int shift = 0; shift < 32; shift += 8) sum += Math.abs((a >>> shift & 0xFF) - (b >>> shift & 0xFF));
        return sum;
    }

    record Span(int start, int end)
    {
        int width()
        {
            return end - start;
        }
    }
}

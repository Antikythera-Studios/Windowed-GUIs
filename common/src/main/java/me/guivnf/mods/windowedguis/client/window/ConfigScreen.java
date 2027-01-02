package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import com.mojang.blaze3d.vertex.PoseStack;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import me.guivnf.mods.windowedguis.compat.McCompat;

import me.guivnf.mods.windowedguis.config.DebugInfo;
import me.guivnf.mods.windowedguis.config.WindowedGuisConfig;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

public class ConfigScreen extends Screen
{
    private static final int ROW_W = 220;
    private static final int ROW_H = 22;
    private static final int VIEWPORT_TOP = 30;

    private final Screen parent;
    private final List<AbstractWidget> scrollRows = new ArrayList<>();
    private int scrollRow = 0;
    private int maxScrollRow = 0;
    private int visibleRows = 0;
    private int viewportBottom = 0;
    private boolean draggingScrollbar = false;

    public ConfigScreen(Screen parent)
    {
        super(text("title"));
        this.parent = parent;
    }

    @Override
    protected void init()
    {
        scrollRows.clear();
        int cx = width / 2;
        int w = ROW_W;
        int x = cx - w / 2;

        addRow(new IntSlider(x, 0, w, 20,
            text("max_visible_tabs"),
            WindowedGuisConfig.maxVisibleTabs,
            WindowedGuisConfig.MIN_MAX_VISIBLE_TABS,
            WindowedGuisConfig.MAX_MAX_VISIBLE_TABS,
            v -> WindowedGuisConfig.maxVisibleTabs = v));

        addRow(boolButton(x, 0, w, 20,
            text("hide_taskbar"),
            () -> WindowedGuisConfig.hideTaskbar,
            v -> WindowedGuisConfig.hideTaskbar = v));

        addRow(boolButton(x, 0, w, 20,
            text("show_options_button"),
            () -> WindowedGuisConfig.showOptionsBtn,
            v -> WindowedGuisConfig.showOptionsBtn = v));

        addRow(boolButton(x, 0, w, 20,
            text("show_minimize_button"),
            () -> WindowedGuisConfig.showMinimizeBtn,
            v -> WindowedGuisConfig.showMinimizeBtn = v));

        addRow(boolButton(x, 0, w, 20,
            text("show_close_button"),
            () -> WindowedGuisConfig.showCloseBtn,
            v -> WindowedGuisConfig.showCloseBtn = v));

        addRow(boolButton(x, 0, w, 20,
            text("chrome_on_tab_row"),
            () -> WindowedGuisConfig.chromeOnTabRow,
            v -> WindowedGuisConfig.chromeOnTabRow = v));

        addRow(boolButton(x, 0, w, 20,
            text("transparent_chrome"),
            () -> WindowedGuisConfig.transparentChromeBg,
            v -> WindowedGuisConfig.transparentChromeBg = v));

        addRow(boolButton(x, 0, w, 20,
            text("hide_inventory"),
            () -> WindowedGuisConfig.hideInventoryInContainers,
            v -> WindowedGuisConfig.hideInventoryInContainers = v));

        addRow(McCompat.button(x, 0, w, 20, sideText(), b ->
        {
            WindowedGuisConfig.taskbarSide = WindowedGuisConfig.taskbarSide.next();
            b.setMessage(sideText());
        }));

        addRow(boolButton(x, 0, w, 20,
            text("auto_hide_taskbar"),
            () -> WindowedGuisConfig.autoHideTaskbar,
            v -> WindowedGuisConfig.autoHideTaskbar = v));

        addRow(boolButton(x, 0, w, 20,
            text("snap_windows"),
            () -> WindowedGuisConfig.snapWindows,
            v -> WindowedGuisConfig.snapWindows = v));

        addRow(McCompat.button(x, 0, w, 20,
            text("copy_debug_info"),
            b ->
            {
                minecraft.keyboardHandler.setClipboard(DebugInfo.collect());
                b.setMessage(text("copied"));
            }));

        addRow(McCompat.button(x, 0, w, 20,
            text("blacklist"),
            b -> minecraft.setScreen(new ScreenBlacklistScreen(this))));

        addRenderableWidget(McCompat.button(cx - 105, height - 30, 100, 20,
            text("reset"),
            b -> {
                WindowedGuisConfig.resetToDefaults();

                clearWidgets();
                init();
            }));
        addRenderableWidget(McCompat.button(cx + 5, height - 30, 100, 20,
            CommonComponents.GUI_DONE,
            b -> onClose()));

        layoutRows();
    }

    private void addRow(AbstractWidget w)
    {
        addRenderableWidget(w);
        scrollRows.add(w);
    }

    private void layoutRows()
    {
        viewportBottom = height - 36;
        int usable = Math.max(ROW_H, viewportBottom - VIEWPORT_TOP);
        visibleRows = Math.max(1, usable / ROW_H);
        maxScrollRow = Math.max(0, scrollRows.size() - visibleRows);
        scrollRow = Mth.clamp(scrollRow, 0, maxScrollRow);

        for (int i = 0; i < scrollRows.size(); i++)
        {
            AbstractWidget w = scrollRows.get(i);
            int slot = i - scrollRow;
            boolean shown = slot >= 0 && slot < visibleRows;
            w.visible = shown;
            w.active = shown;
            if (shown)
            {
                McCompat.setWidgetY(w, VIEWPORT_TOP + slot * ROW_H);
            }
            else
            {
                McCompat.setWidgetY(w, -1000);
            }
        }
    }

    @Override
    public void onClose()
    {
        WindowedGuisConfig.save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta)
    {
        if (maxScrollRow > 0 && delta != 0)
        {
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(delta), 0, maxScrollRow);
            layoutRows();
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button)
    {
        if (maxScrollRow > 0 && button == 0 && overScrollbar(mx, my))
        {
            draggingScrollbar = true;
            scrollToMouse(my);
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (draggingScrollbar && button == 0)
        {
            scrollToMouse(my);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button)
    {
        if (button == 0) draggingScrollbar = false;
        return super.mouseReleased(mx, my, button);
    }

    private int scrollbarX()
    {
        return width / 2 + ROW_W / 2 + 6;
    }

    private boolean overScrollbar(double mx, double my)
    {
        int sx = scrollbarX();
        return mx >= sx && mx <= sx + 6 && my >= VIEWPORT_TOP && my <= viewportBottom;
    }

    private void scrollToMouse(double my)
    {
        double frac = (my - VIEWPORT_TOP) / Math.max(1, viewportBottom - VIEWPORT_TOP);
        scrollRow = Mth.clamp((int) Math.round(frac * maxScrollRow), 0, maxScrollRow);
        layoutRows();
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partial)
    {
        GuiGraphics gg = new GuiGraphics(pose);
        layoutRows();
        renderBackground(pose);
        super.render(pose, mouseX, mouseY, partial);
        gg.drawCenteredString( font, title, width / 2, 12, 0xFFFFFFFF);
        renderScrollbar(gg);
    }

    private void renderScrollbar(GuiGraphics gg)
    {
        if (maxScrollRow <= 0) return;
        int sx = scrollbarX();
        int trackTop = VIEWPORT_TOP;
        int trackBottom = viewportBottom;
        int trackH = Math.max(1, trackBottom - trackTop);
        Sprite.SCROLLBAR.draw(gg, new Area(sx, trackTop, 6, trackBottom - trackTop), 0);

        int total = scrollRows.size();
        int thumbH = Math.max(12, (int) ((long) trackH * visibleRows / total));
        int travel = trackH - thumbH;
        int thumbY = trackTop + (maxScrollRow == 0 ? 0 : (int) ((long) travel * scrollRow / maxScrollRow));
        Sprite.SCROLLBAR.draw(gg, new Area(sx, thumbY, 6, thumbH), 1);
    }

    private static Button boolButton(int x, int y, int w, int h, Component label,
                                     BooleanSupplier get, Consumer<Boolean> set)
    {
        return McCompat.button(x, y, w, h, fmtBool(label, get.getAsBoolean()), b -> {
            boolean nv = !get.getAsBoolean();
            set.accept(nv);
            b.setMessage(fmtBool(label, nv));
        });
    }

    private static Component fmtBool(Component label, boolean v)
    {
        return CommonComponents.optionStatus(label, v);
    }

    private static Component sideText()
    {
        return CommonComponents.optionNameValue(text("taskbar_side"), WindowedGuisConfig.taskbarSide.label());
    }

    private static Component text(String name)
    {
        return new TranslatableComponent("windowedguis.config." + name);
    }

    private static final class IntSlider extends AbstractSliderButton
    {
        private final Component label;
        private final int min, max;
        private final IntConsumer onChange;

        IntSlider(int x, int y, int w, int h, Component label, int initial,
                  int min, int max, IntConsumer onChange)
        {
            super(x, y, w, h, TextComponent.EMPTY.copy(),
                (initial - min) / (double) Math.max(1, max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.onChange = onChange;
            updateMessage();
        }

        private int current()
        {
            return (int) Math.round(min + value * (max - min));
        }

        @Override
        protected void updateMessage()
        {
            setMessage(CommonComponents.optionNameValue(label, new TextComponent(Integer.toString(current()))));
        }

        @Override
        protected void applyValue()
        {
            onChange.accept(current());
        }
    }
}

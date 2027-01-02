package me.guivnf.mods.windowedguis.client.window;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import me.guivnf.mods.windowedguis.compat.McCompat;
import net.minecraft.client.Minecraft;
import me.guivnf.mods.windowedguis.client.draw.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

abstract class TextPopup
{
    static final int PADDING = 5;
    static final int FIELD_HEIGHT = 14;
    private static final int TEXT_INSET = 3;
    private static final float ABOVE_ITEMS = 400f;

    final FocusBox box;
    private boolean open;

    TextPopup(Component title, int maxLength)
    {
        box = new FocusBox(Minecraft.getInstance().font, 0, 0, 10, FIELD_HEIGHT, title);
        box.setBordered(false);
        box.setMaxLength(maxLength);
    }

    abstract Area area();
    abstract Area fieldArea(Area area);
    abstract void renderExtras(GuiGraphics gg, Area area, int mouseX, int mouseY);
    abstract void submit();
    abstract void clickInside(Area area, double mx, double my);

    void clickOutside()
    {
        box.focus(false);
    }

    boolean isOpen()
    {
        return open;
    }

    boolean isTyping()
    {
        return open && box.isFocused();
    }

    void open()
    {
        open = true;
        box.focus(true);
        box.moveCursorToEnd();
        box.setHighlightPos(0);
    }

    void close()
    {
        open = false;
        box.focus(false);
    }

    boolean contains(double mx, double my)
    {
        return open && area().contains(mx, my);
    }

    void tick()
    {
        if (open) box.tick();
    }

    void render(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        if (!open) return;
        Area area = area();
        gg.pose().pushPose();
        gg.pose().translate(0f, 0f, ABOVE_ITEMS);
        Sprite.PANEL.draw(gg, area);
        Sprite.TEXT_FIELD.draw(gg, fieldArea(area), box.isFocused() ? 1 : 0);
        layoutBox(area);
        box.setTextColor(GuiColors.TEXT_IN_FIELD.argb());
        box.render(gg.pose(), mouseX, mouseY, partial);
        renderExtras(gg, area, mouseX, mouseY);
        gg.pose().popPose();
    }

    private void layoutBox(Area area)
    {
        Area field = fieldArea(area);
        box.x = (field.x() + TEXT_INSET);
        McCompat.setWidgetY(box, field.y() + TEXT_INSET);
        box.setWidth(field.width() - 2 * TEXT_INSET);
    }

    boolean mouseClicked(double mx, double my, int button)
    {
        if (!open) return false;
        Area area = area();
        if (!area.contains(mx, my))
        {
            clickOutside();
            return false;
        }
        layoutBox(area);
        if (fieldArea(area).contains(mx, my))
        {
            box.focus(true);
            box.mouseClicked(mx, my, button);
        }
        else clickInside(area, mx, my);
        return true;
    }

    boolean keyPressed(int key, int scancode, int mods)
    {
        if (!open) return false;
        if (key == GLFW.GLFW_KEY_ESCAPE)
        {
            close();
            return true;
        }
        if (!box.isFocused()) return false;
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) submit();
        else box.keyPressed(key, scancode, mods);
        return true;
    }

    boolean charTyped(char c, int mods)
    {
        if (!isTyping()) return false;
        box.charTyped(c, mods);
        return true;
    }

    static final class FocusBox extends EditBox
    {
        private Component hint;

        FocusBox(Font font, int x, int y, int width, int height, Component title)
        {
            super(font, x, y, width, height, title);
        }

        void setHint(Component text)
        {
            hint = text;
        }

        @Override
        public void renderButton(PoseStack pose, int mouseX, int mouseY, float partial)
        {
            super.renderButton(pose, mouseX, mouseY, partial);
            if (hint != null && getValue().isEmpty() && !isFocused()) Minecraft.getInstance().font.drawShadow(pose, hint, x, y, -1);
        }

        void focus(boolean focused)
        {
            setFocused(focused);
        }
    }
}

package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.network.chat.Component;

abstract class TextPopup
{
    static final int PADDING = 5;
    static final int FIELD_HEIGHT = 14;
    private static final int TEXT_INSET = 3;

    final EditBox box;
    private boolean open;

    TextPopup(Component title, int maxLength)
    {
        box = new EditBox(Minecraft.getInstance().font, 0, 0, 10, FIELD_HEIGHT, title);
        box.setBordered(false);
        box.setMaxLength(maxLength);
    }

    abstract Area area();
    abstract Area fieldArea(Area area);
    abstract void renderExtras(GuiGraphicsExtractor gg, Area area, int mouseX, int mouseY);
    abstract void submit();
    abstract void clickInside(Area area, double mx, double my);

    void clickOutside()
    {
        box.setFocused(false);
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
        box.setFocused(true);
        box.moveCursorToEnd(false);
        box.setHighlightPos(0);
    }

    void close()
    {
        open = false;
        box.setFocused(false);
    }

    boolean contains(double mx, double my)
    {
        return open && area().contains(mx, my);
    }

    void render(GuiGraphicsExtractor gg, int mouseX, int mouseY, float partial)
    {
        if (!open) return;
        Area area = area();
        gg.nextStratum();
        Sprite.PANEL.draw(gg, area);
        Sprite.TEXT_FIELD.draw(gg, fieldArea(area), box.isFocused() ? 1 : 0);
        layoutBox(area);
        box.setTextColor(GuiColors.TEXT_IN_FIELD.argb());
        box.extractRenderState(gg, mouseX, mouseY, partial);
        renderExtras(gg, area, mouseX, mouseY);
    }

    private void layoutBox(Area area)
    {
        Area field = fieldArea(area);
        box.setX(field.x() + TEXT_INSET);
        box.setY(field.y() + TEXT_INSET);
        box.setWidth(field.width() - 2 * TEXT_INSET);
    }

    boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)
    {
        if (!open) return false;
        double mx = event.x();
        double my = event.y();
        Area area = area();
        if (!area.contains(mx, my))
        {
            clickOutside();
            return false;
        }
        layoutBox(area);
        if (fieldArea(area).contains(mx, my))
        {
            box.setFocused(true);
            box.mouseClicked(event, doubleClick);
        }
        else clickInside(area, mx, my);
        return true;
    }

    boolean keyPressed(KeyEvent event)
    {
        if (!open) return false;
        if (event.isEscape())
        {
            close();
            return true;
        }
        if (!box.isFocused()) return false;
        if (event.isConfirmation()) submit();
        else box.keyPressed(event);
        return true;
    }

    boolean charTyped(CharacterEvent event)
    {
        if (!isTyping()) return false;
        box.charTyped(event);
        return true;
    }

    boolean preeditUpdated(PreeditEvent event)
    {
        if (!isTyping()) return false;
        box.preeditUpdated(event);
        return true;
    }
}

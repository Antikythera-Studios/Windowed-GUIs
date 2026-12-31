package me.guivnf.mods.windowedguis.client.window;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import me.guivnf.mods.windowedguis.WindowedGuisMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class DesktopScreen extends Screen
{
    private final List<Window> windows = new ArrayList<>();
    private Window focused;
    private boolean pendingHideAll;

    public DesktopScreen()
    {
        super(Component.literal("WindowedGuis Desktop"));
    }

    public List<Window> getWindows()
    {
        return windows;
    }

    public void addWindow(Window w)
    {
        windows.add(w);
        focused = w;
    }

    public void removeWindow(Window w)
    {
        windows.remove(w);
        if (focused == w)
        {
            focused = windows.isEmpty() ? null : windows.get(windows.size() - 1);
        }
    }

    public void detachWindows()
    {
        windows.clear();
        focused = null;
    }

    public void dropClassKeyedWindows()
    {
        for (Window w : new ArrayList<>(windows))
        {
            if (w.getStateKey() instanceof Class<?>)
            {
                w.discardSilently();
            }
        }
    }

    public void dropWindowsByKey(Object key)
    {
        if (key == null) return;
        for (Window w : new ArrayList<>(windows))
        {
            if (key.equals(w.getStateKey()))
            {
                w.discardSilently();
            }
        }
    }

    public boolean isEmpty()
    {
        return windows.isEmpty();
    }

    public void focusWindow(Window w)
    {
        if (windows.remove(w))
        {
            windows.add(w);
            focused = w;
        }
    }

    public Window findWindowFor(AbstractContainerScreen<?> screen)
    {
        for (Window w : windows) if (w.getChild() == screen) return w;
        return null;
    }

    public boolean hasWindowFor(AbstractContainerScreen<?> screen)
    {
        for (Window w : windows)
        {
            if (w.getChild() == screen) return true;
        }
        return false;
    }

    private Window topAt(double mx, double my)
    {
        for (int i = windows.size() - 1; i >= 0; i--)
        {
            Window w = windows.get(i);
            if (w.hitWindow(mx, my)) return w;
        }
        return null;
    }

    public boolean isOverOwnArea(double mx, double my)
    {
        return Taskbar.wantsMouseAt(mx, my) || topAt(mx, my) != null;
    }

    private void focus(Window w)
    {
        if (w == null || focused == w) return;
        Window prev = focused;
        windows.remove(w);
        windows.add(w);
        focused = w;
        if (prev != null) prev.closeDropdown();
    }

    @Override
    protected void init()
    {
        super.init();
        WindowManager.restoreHidden(this);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {

        boolean parkCursor = isOverOwnArea(mouseX, mouseY);
        Minecraft mc = Minecraft.getInstance();
        me.guivnf.mods.windowedguis.mixin.accessor.MouseHandlerAccessor mh =
            (me.guivnf.mods.windowedguis.mixin.accessor.MouseHandlerAccessor) mc.mouseHandler;
        double savedMx = 0, savedMy = 0;
        if (parkCursor)
        {
            savedMx = mh.windowedguis$getXpos();
            savedMy = mh.windowedguis$getYpos();
            mh.windowedguis$setXpos(-9999);
            mh.windowedguis$setYpos(-9999);
        }
        try
        {
            me.guivnf.mods.windowedguis.client.compat.ScreenEventBridge
                .fireBackgroundDrawn(this, gg);
        }
        finally
        {
            if (parkCursor)
            {
                mh.windowedguis$setXpos(savedMx);
                mh.windowedguis$setYpos(savedMy);
            }
        }

        com.mojang.blaze3d.systems.RenderSystem.clear(
            org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
            Minecraft.ON_OSX);

        super.render(gg, mouseX, mouseY, partial);

        if (!deferWindowLayer)
        {
            renderWindowLayer(gg, mouseX, mouseY, partial);
        }
    }

    public static boolean deferWindowLayer = false;

    public void renderWindowLayer(GuiGraphics gg, int mouseX, int mouseY, float partial)
    {
        gg.flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(
            org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
            Minecraft.ON_OSX);

        boolean taskbarCovers = Taskbar.wantsMouseAt(mouseX, mouseY);
        Window hovered = taskbarCovers ? null : topAt(mouseX, mouseY);
        boolean mouseInEmptyDesktop = !taskbarCovers && hovered == null;

        int overlayMx = mouseInEmptyDesktop ? mouseX : Integer.MIN_VALUE / 2;
        int overlayMy = mouseInEmptyDesktop ? mouseY : Integer.MIN_VALUE / 2;

        me.guivnf.mods.windowedguis.compat.ftblib.FtbLibSidebarCompat
            .renderGlobal(gg, overlayMx, overlayMy, partial);

        me.guivnf.mods.windowedguis.compat.darkmode.DarkModeEverywhereCompat
            .renderGlobal(gg, overlayMx, overlayMy, partial);

        for (int i = 0; i < windows.size(); i++)
        {
            if (i > 0)
            {
                com.mojang.blaze3d.systems.RenderSystem.clear(
                    org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
                    net.minecraft.client.Minecraft.ON_OSX);
            }
            Window w = windows.get(i);

            boolean isInventory = w.getChild()
                instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen;
            boolean canSeeMouse = mouseInEmptyDesktop || w == hovered || isInventory;
            int mx = canSeeMouse ? mouseX : Integer.MIN_VALUE / 2;
            int my = canSeeMouse ? mouseY : Integer.MIN_VALUE / 2;
            w.render(gg, mx, my, partial);
        }

        com.mojang.blaze3d.systems.RenderSystem.clear(
            org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
            net.minecraft.client.Minecraft.ON_OSX);
        Taskbar.render(gg, mouseX, mouseY, partial);

        com.mojang.blaze3d.systems.RenderSystem.clear(
            org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT,
            net.minecraft.client.Minecraft.ON_OSX);
        if (Taskbar.wantsMouseAt(mouseX, mouseY))
        {
            Taskbar.renderTooltip(gg, mouseX, mouseY);
        }
        else if (hovered != null)
        {
            WindowManager.beginFinalTooltipPass();
            try
            {
                hovered.renderTooltipOnly(gg, mouseX, mouseY);
            }
            finally
            {
                WindowManager.endFinalTooltipPass();
            }
        }

    }

    @Override
    public boolean mouseClicked(double mx, double my, int button)
    {

        if (Taskbar.wantsMouseAt(mx, my))
        {
            if (Taskbar.mouseClicked(mx, my, button)) return true;
        }

        Window onTop = topAt(mx, my);
        if (onTop == null)
        {
            if (me.guivnf.mods.windowedguis.compat.ftblib.FtbLibSidebarCompat
                .clickGlobal(mx, my, button)) return true;
            if (me.guivnf.mods.windowedguis.compat.darkmode.DarkModeEverywhereCompat
                .clickGlobal(mx, my, button)) return true;
        }

        if (onTop == null) return false;
        focus(onTop);
        return onTop.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button)
    {
        if (Taskbar.mouseReleased(mx, my, button)) return true;
        if (me.guivnf.mods.windowedguis.compat.ftblib.FtbLibSidebarCompat
                .releaseGlobal(mx, my, button)) return true;
        if (focused != null && focused.mouseReleased(mx, my, button)) return true;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy)
    {
        if (Taskbar.isResizing()
            && Taskbar.mouseDragged(mx, my, button, dx, dy)) return true;
        if (focused != null && focused.mouseDragged(mx, my, button, dx, dy)) return true;
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double delta)
    {
        Window hit = topAt(mx, my);
        if (hit != null && hit.mouseScrolled(mx, my, dx, delta)) return true;
        return super.mouseScrolled(mx, my, dx, delta);
    }

    @Override
    public boolean keyPressed(int key, int scancode, int mods)
    {
        Minecraft mc = Minecraft.getInstance();

        if (key == GLFW.GLFW_KEY_ESCAPE)
        {
            WindowedGuisMod.debug("[WG] keyPressed Esc windows={} (deferring hideAll)", windows.size());
            pendingHideAll = true;
            return true;
        }

        if (mc.options.keyInventory.matches(key, scancode))
        {
            if (focused != null && windowedguis$hasFocusedTextInput(focused.getChild())
                && focused.keyPressed(key, scancode, mods))
            {
                return true;
            }
            WindowedGuisMod.debug("[WG] keyPressed E windows={} (deferring hideAll)", windows.size());
            pendingHideAll = true;
            return true;
        }

        if (focused != null && focused.keyPressed(key, scancode, mods)) return true;
        return super.keyPressed(key, scancode, mods);
    }

    private static boolean windowedguis$hasFocusedTextInput(AbstractContainerScreen<?> child)
    {
        if (child == null) return false;
        GuiEventListener f = child.getFocused();
        return f instanceof EditBox eb && eb.isFocused() && eb.isVisible();
    }

    @Override
    public boolean keyReleased(int key, int scancode, int mods)
    {
        if (focused != null && focused.keyReleased(key, scancode, mods)) return true;
        return false;
    }

    @Override
    public boolean charTyped(char c, int mods)
    {
        if (focused != null && focused.charTyped(c, mods)) return true;
        return false;
    }

    @Override
    public void tick()
    {
        if (pendingHideAll)
        {
            pendingHideAll = false;
            WindowedGuisMod.debug("[WG] tick running deferred hideAll");
            WindowManager.hideAll();
            return;
        }
        windows.removeIf(Window::isClosed);
        WindowManager.getMinimized().removeIf(Window::isClosed);
        if (windows.isEmpty()
            && WindowManager.getMinimized().isEmpty()
            && WindowManager.getCurrentDesktopOrNull() == this)
        {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        for (Window w : new ArrayList<>(windows)) w.tick();

        for (Window w : new ArrayList<>(WindowManager.getMinimized())) w.tick();

        WindowStatePersistence.flushIfDirty();
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    @Override
    public void removed()
    {

        List<Window> copy = new ArrayList<>(windows);
        windows.clear();
        focused = null;
        for (Window w : copy)
        {
            WindowManager.stashHidden(w);
        }
        WindowManager.onDesktopRemoved(this);
    }
}

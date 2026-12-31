package me.guivnf.mods.windowedguis.client.window;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class TaskbarGroup
{
    final Class<?> type;
    final List<Window> windows = new ArrayList<>();
    Area area;

    private TaskbarGroup(Class<?> type)
    {
        this.type = type;
    }

    static List<TaskbarGroup> current()
    {
        Map<Class<?>, TaskbarGroup> groups = new LinkedHashMap<>();
        for (Window window : WindowManager.getAllOpenWindows())
        {
            groups.computeIfAbsent(window.getChild().getClass(), TaskbarGroup::new).windows.add(window);
        }
        return new ArrayList<>(groups.values());
    }

    boolean isAt(double mx, double my)
    {
        return area != null && area.contains(mx, my);
    }

    boolean isMinimized()
    {
        return windows.stream().allMatch(Window::isMinimized);
    }

    boolean contains(Window window)
    {
        return windows.contains(window);
    }

    ContainerStatus status()
    {
        return windows.stream().flatMap(window -> window.getTabs().stream()).map(Tab::status)
            .reduce(ContainerStatus.IDLE, ContainerStatus::merge);
    }

    int tint()
    {
        int first = windows.get(0).activeTab().tintColor;
        return windows.stream().allMatch(window -> window.activeTab().tintColor == first) ? first : Sprite.NO_TINT;
    }
}

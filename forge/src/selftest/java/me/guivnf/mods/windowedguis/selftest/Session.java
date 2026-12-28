package me.guivnf.mods.windowedguis.selftest;

import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.ClassDefinition;
import java.lang.instrument.Instrumentation;
import java.lang.invoke.MethodHandles;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.jar.JarFile;

final class Session
{
    private static final String ROOT = "me.guivnf.mods.windowedguis.";
    private static final String TESTS = ROOT + "selftest.";
    private static final String MIXINS = ROOT + "mixin.";

    private final Path command;
    private Map<String, byte[]> running;

    private Session(Path command) throws IOException
    {
        this.command = command;
        running = classes(Path.of(System.getProperty("wg.modjar")));
    }

    static void serve(Path command) throws Exception
    {
        Session session = new Session(command);
        SelfTest.log("READY");
        while (true)
        {
            if (Files.exists(command)) session.runCommand();
            Thread.sleep(20);
        }
    }

    private void runCommand() throws Exception
    {
        Properties wanted = new Properties();
        try (InputStream in = Files.newInputStream(command)) { wanted.load(in); }
        Files.delete(command);
        wanted.forEach((key, value) -> System.setProperty("wg." + key, value.toString()));
        try
        {
            Map<String, byte[]> built = classes(Path.of(wanted.getProperty("mod")));
            Minecraft.getInstance().submit(() -> swap(built)).get();
            running = built;
            Class<?> tests = new Fresh(classes(Path.of(wanted.getProperty("tests")))).loadClass(TESTS + "SelfTest");
            var constructor = tests.getDeclaredConstructor();
            constructor.setAccessible(true);
            var run = tests.getDeclaredMethod("runOnce");
            run.setAccessible(true);
            run.invoke(constructor.newInstance());
        }
        catch (Throwable failure)
        {
            SelfTest.log("RESTART " + (failure.getCause() == null ? failure : failure.getCause()));
        }
    }

    private void swap(Map<String, byte[]> built)
    {
        Instrumentation instrumentation = (Instrumentation) System.getProperties().get("wg.instrumentation");
        Map<String, Class<?>> loaded = new HashMap<>();
        for (Class<?> type : instrumentation.getAllLoadedClasses())
        {
            if (type.getName().startsWith(ROOT) && !type.getName().startsWith(TESTS)) loaded.put(type.getName(), type);
        }
        List<ClassDefinition> changed = new ArrayList<>();
        List<byte[]> added = new ArrayList<>();
        built.forEach((name, code) ->
        {
            if (Arrays.equals(code, running.get(name))) return;
            if (name.startsWith(MIXINS)) throw new IllegalStateException("mixin changed: " + name);
            Class<?> old = loaded.get(name);
            if (old == null) added.add(code);
            else changed.add(new ClassDefinition(old, code));
        });
        try
        {
            for (byte[] code : added) define(code, loaded);
            if (!changed.isEmpty()) instrumentation.redefineClasses(changed.toArray(ClassDefinition[]::new));
        }
        catch (ReflectiveOperationException | java.lang.instrument.UnmodifiableClassException e)
        {
            throw new IllegalStateException(e);
        }
        SelfTest.log("SWAPPED " + changed.size() + " changed, " + added.size() + " added");
    }

    private static void define(byte[] code, Map<String, Class<?>> loaded) throws ReflectiveOperationException
    {
        IllegalArgumentException wrongPackage = null;
        Map<String, Class<?>> neighbours = new HashMap<>();
        loaded.values().forEach(type -> neighbours.putIfAbsent(type.getPackageName(), type));
        for (Class<?> neighbour : neighbours.values())
        {
            try
            {
                MethodHandles.privateLookupIn(neighbour, MethodHandles.lookup()).defineClass(code);
                return;
            }
            catch (IllegalArgumentException e) { wrongPackage = e; }
        }
        throw new IllegalStateException("no loaded class shares its package", wrongPackage);
    }

    private static Map<String, byte[]> classes(Path jar) throws IOException
    {
        Map<String, byte[]> found = new HashMap<>();
        try (JarFile file = new JarFile(jar.toFile()))
        {
            for (var entry : file.stream().filter(e -> e.getName().endsWith(".class")).toList())
            {
                String name = entry.getName().replace('/', '.').substring(0, entry.getName().length() - 6);
                if (!name.startsWith(ROOT)) continue;
                try (InputStream in = file.getInputStream(entry)) { found.put(name, in.readAllBytes()); }
            }
        }
        return found;
    }

    private static final class Fresh extends ClassLoader
    {
        private final Map<String, byte[]> code;

        Fresh(Map<String, byte[]> code)
        {
            super(Session.class.getClassLoader());
            this.code = code;
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException
        {
            synchronized (getClassLoadingLock(name))
            {
                Class<?> found = findLoadedClass(name);
                if (found != null) return found;
                byte[] bytes = code.get(name);
                return bytes == null ? super.loadClass(name, resolve) : defineClass(name, bytes, 0, bytes.length);
            }
        }
    }
}

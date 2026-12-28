package de.brickforceaurora.launcher;

import java.io.BufferedReader;
import java.io.File;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;

import org.lwjgl.glfw.GLFW;

import me.lauriichan.snowframe.ImGUIModule;
import me.lauriichan.snowframe.SnowFrame;
import me.lauriichan.snowframe.resource.source.IDataSource;
import me.lauriichan.snowframe.util.Version;

public final class Main {

    private Main() {
        throw new UnsupportedOperationException();
    }

    public static final String JAR_FILE_NAME;

    static {
        String jarName = null;
        try {
            jarName = new File(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getName();
        } catch (URISyntaxException _) {
        }
        JAR_FILE_NAME = jarName;
    }

    private static final AtomicBoolean SHUT_DOWN = new AtomicBoolean(false);
    private static SnowFrame<? extends ILaunchApp<?>> snowFrame;
    private static Version version = new Version(0, 0, 0);

    public static void main(final String[] args) throws Exception {
        snowFrame = /*Arrays.stream(args).anyMatch(str -> "--install".equalsIgnoreCase(str)) ? InstallerApp.init(args) :*/ LauncherApp.init(args);

        // DO UPDATES BEFORE STARTUP CHAIN
        final IDataSource source = snowFrame.resource("META-INF/maven/de.brickforceaurora.launcher/launcher/pom.properties");
        if (source.exists()) {
            final Properties properties = new Properties();
            try (BufferedReader reader = source.openReader()) {
                properties.load(reader);
            }
            // If we don't know our version we choose 0.0.0 as its not a release
            if (properties.containsKey("version")) {
                version = Version.parse(properties.getProperty("version"));
            }
        }

        snowFrame.lifecycle().execute(SnowFrame.LIFECYCLE_CHAIN_STARTUP);
        snowFrame.lifecycle().execute(ImGUIModule.STARTUP_CHAIN);
    }
    
    public static SnowFrame<? extends ILaunchApp<?>> snowFrame() {
        return snowFrame;
    }

    public static Version version() {
        return version;
    }

    public static boolean isShutdown() {
        return SHUT_DOWN.get();
    }

    public static void shutdown() {
        if (!SHUT_DOWN.compareAndSet(false, true)) {
            return;
        }
        GLFW.glfwSetWindowShouldClose(snowFrame.module(ImGUIModule.class).windowPointer(), true);
    }

}
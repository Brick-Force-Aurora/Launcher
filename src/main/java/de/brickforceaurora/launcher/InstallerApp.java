package de.brickforceaurora.launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ScheduledExecutorService;

import de.brickforceaurora.launcher.installer.InstallerUI;
import de.brickforceaurora.launcher.ui.clay.RenderManager;
import de.brickforceaurora.launcher.ui.dialog.DialogManager;
import de.brickforceaurora.launcher.ui.imgui.ImGuiConsole.LogHistory;
import de.brickforceaurora.launcher.ui.imgui.ImGuiStyler;
import de.brickforceaurora.launcher.util.IOUtil;
import de.brickforceaurora.launcher.util.OSType;
import imgui.ImGui;
import imgui.flag.ImGuiConfigFlags;
import me.lauriichan.laylib.logger.ISimpleLogger;
import me.lauriichan.snowframe.ImGUIModule;
import me.lauriichan.snowframe.SnowFrame;
import me.lauriichan.snowframe.extension.IConditionMap;
import me.lauriichan.snowframe.lifecycle.Lifecycle;
import me.lauriichan.snowframe.lifecycle.LifecyclePhase.Stage;
import me.lauriichan.snowframe.util.logger.FileLogger;

public final class InstallerApp implements ILaunchApp<InstallerApp> {

    public static final LogHistory LOG_HISTORY = LauncherApp.LOG_HISTORY;
    public static final ISimpleLogger LOGGER = LauncherApp.LOGGER;
    public static final ScheduledExecutorService SCHEDULER = LauncherApp.SCHEDULER;

    private static SnowFrame<InstallerApp> snowFrame;

    static SnowFrame<InstallerApp> init(final String[] args) {
        if (snowFrame != null) {
            return snowFrame;
        }

        // TODO: Do actual command line parsing
        LOGGER.setDebug(Arrays.stream(args).anyMatch("--debug"::equalsIgnoreCase));

        snowFrame = SnowFrame.builder(new InstallerApp()).logger(LOGGER).build();
        return snowFrame;
    }
    private RenderManager renderManager;
    private DialogManager dialogManager;
    private InstallerUI installerUserInterface;

    @Override
    public void setupConditionMap(IConditionMap conditionMap) {
        conditionMap.value(CondConstant.PROP_IS_LINUX_OS, CondConstant.OS == OSType.LINUX);
        conditionMap.value(CondConstant.PROP_IS_WIN_OS, CondConstant.OS == OSType.WINDOWS);
        conditionMap.value(CondConstant.PROP_IS_MAC_OS, CondConstant.OS == OSType.MAC);
    }

    @Override
    public void registerLifecycle(Lifecycle<InstallerApp> lifecycle) {
        lifecycle.startupChain().register("load", Stage.PRE, frame -> {
            Path appDirectory = LauncherApp.APP_DIRECTORY.toPath();
            frame.resourceManager().register("app", appDirectory);
        }).register("ready", Stage.MAIN, frame -> {
            Path tempDirectory = Files.createTempDirectory("bf-installer");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    IOUtil.delete(tempDirectory);
                } catch (IOException _) {}
            }));
            frame.resourceManager().register("tmp", tempDirectory.resolve("tmp"));
            frame.resourceManager().register("data", tempDirectory.resolve("data"));
            
            renderManager = new RenderManager(frame);
        });
        lifecycle.shutdownChain().register("shutdown", Stage.POST, frame -> {
            if (frame.logger() instanceof final FileLogger logger) {
                logger.close();
            }
        });
        lifecycle.chainOrThrow(ImGUIModule.STARTUP_CHAIN).register("setup", Stage.POST, _ -> {
            ImGui.getIO().addConfigFlags(ImGuiConfigFlags.ViewportsEnable);
        }).register("init", Stage.POST, frame -> {
            frame.module(ImGUIModule.class)
                .setWindowIcon(frame.externalResource("jar://image/logo.png", "data://resources/image/logo.png"));
            FontAtlas.load(frame);
            ImGui.getIO().setIniFilename(null);
            ImGui.getIO().setFontDefault(FontAtlas.NOTO_SANS_NORMAL);
            ImGuiStyler.apply();

            Constant.updateVariables();
        }).register("start", Stage.PRE, frame -> {
            TextureAtlas.load(frame);

            dialogManager = new DialogManager();
            installerUserInterface = new InstallerUI(this);
        }).register("start", Stage.POST, frame -> {
            // We call Main.shutdown(), this will notify the GLFW to close.
            // However we already know it should close since this lambda is called.
            // So either the user requested to close, which means the application isn't aware yet, so we make it aware.
            // Or Main.shutdown() was called already in which case this does nothing.
            Main.shutdown();
            frame.lifecycle().execute(SnowFrame.LIFECYCLE_CHAIN_SHUTDOWN);
        });
        lifecycle.chainOrThrow(ImGUIModule.RENDER_CHAIN).register("render", Stage.MAIN, _ -> {
            installerUserInterface.render();
        });
    }

    @Override
    public SnowFrame<InstallerApp> snowFrame() {
        return snowFrame;
    }

    public RenderManager renderManager() {
        return renderManager;
    }
    
    @Override
    public DialogManager dialogManager() {
        return dialogManager;
    }

}

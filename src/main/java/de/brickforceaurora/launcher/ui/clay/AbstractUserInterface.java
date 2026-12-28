package de.brickforceaurora.launcher.ui.clay;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import de.brickforceaurora.launcher.FontAtlas;
import imgui.ImGui;
import imgui.ImGuiViewport;
import imgui.ImVec2;
import imgui.flag.ImGuiWindowFlags;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.snowframe.ImGUIModule;
import me.lauriichan.snowframe.SnowFrame;

public abstract class AbstractUserInterface implements AutoCloseable {

    public static final double SECOND_RATIO = TimeUnit.SECONDS.toNanos(1);

    private final String windowId;
    
    private final LayoutContext layout = new LayoutContext();
    private final RenderManager renderManager;

    protected final AtomicBoolean closed = new AtomicBoolean(false);
    protected final ImVec2 cursorPos = new ImVec2(), windowPos = new ImVec2(), windowSize = new ImVec2();

    protected final ImGUIModule guiModule;
    private KeyboardController controller;
    
    protected ImGuiViewport viewport;

    public AbstractUserInterface(String windowId, RenderManager renderManager, SnowFrame<?> snowFrame) {
        this.windowId = windowId;
        this.renderManager = renderManager;
        this.guiModule = snowFrame.module(ImGUIModule.class);
        setupViewport();
    }

    public LayoutContext layout() {
        return layout;
    }

    public RenderManager renderManager() {
        return renderManager;
    }
    
    public String windowId() {
        return windowId;
    }
    
    public long windowPointer() {
        return controller == null ? 0L : controller.windowPointer();
    }
    
    public boolean isClosed() {
        return closed.get();
    }
    
    protected void setupViewport() {
        this.viewport = ImGui.getMainViewport();
    }
    
    protected void determineWindowPos() {
        if (viewport == null) {
            return;
        }
        viewport.getWorkPos(windowPos);
        viewport.getWorkSize(windowSize);
    }
    
    protected void setupWindow() {
        if (viewport == null) {
            return;
        }
        ImGui.setNextWindowViewport(viewport.getID());
    }
    
    protected String handleKeyboard() {
        long handle = ImGui.getWindowViewport().getPlatformHandle();
        if (controller != null && controller.windowPointer() != handle) {
            controller.release();
            controller = null;
        }
        if (handle == 0L) {
            return "";
        }
        if (controller == null) {
            controller = KeyboardController.of(handle);
        }
        return controller.swap();
    }
    
    protected void updateViewport() {
        ImGuiViewport viewport = ImGui.getWindowViewport();
        if (this.viewport != null && (this.viewport == viewport || this.viewport.getID() == viewport.getID())) {
            return;
        }
        this.viewport = viewport;
    }

    public void render() {
        if (closed.get()) {
            return;
        }
        final float deltaTime = ImGUIModule.DELTA_TIME.get() / (float) SECOND_RATIO;

        ImGui.getMousePos(cursorPos);
        determineWindowPos();

        ImGui.pushFont(FontAtlas.CONSOLE_FONT, 16f);
        try {
            ImGui.setNextWindowPos(windowPos);
            ImGui.setNextWindowBgAlpha(0f);
            ImGui.setNextWindowSize(windowSize);
            ImGui.setNextWindowContentSize(windowSize);
            setupWindow();
            ImGui.begin(windowId, ImGuiWindowFlags.NoCollapse | ImGuiWindowFlags.NoDecoration | ImGuiWindowFlags.NoSavedSettings);
            try {
                updateViewport();
                String typed = handleKeyboard();
                updateState(layout, typed, deltaTime);

                layout.setDimensions(windowSize.x, windowSize.y);

                layout.reset();
                createLayout(layout, deltaTime);
                layout.calculateLayout();
                layout.setPointer(cursorPos.x - windowPos.x, cursorPos.y - windowPos.y, ImGui.isMouseDown(0));
                layout.updateScrollContainers(false, guiModule.scrollDeltaX(), guiModule.scrollDeltaY(), deltaTime);

                renderManager.render(layout, windowPos, ImGui.getWindowDrawList());
            } finally {
                ImGui.end();
            }

            additionalRender(deltaTime);
        } finally {
            ImGui.popFont();
        }

    }

    protected abstract void updateState(LayoutContext layout, String typed, float deltaTime);

    protected abstract void createLayout(LayoutContext layout, float deltaTime);

    protected void additionalRender(float deltaTime) {}

    @Override
    public void close() {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        viewport = null;
        if (controller != null) {
            controller.release();
            controller = null;
        }
        onClose();
    }
    
    protected void onClose() {}
    
}

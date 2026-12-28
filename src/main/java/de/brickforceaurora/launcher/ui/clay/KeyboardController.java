package de.brickforceaurora.launcher.ui.clay;

import java.util.concurrent.atomic.AtomicInteger;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWCharCallback;

import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;

final class KeyboardController {
    
    private static final Long2ObjectMap<KeyboardController> CONTROLLERS = Long2ObjectMaps.synchronize(new Long2ObjectArrayMap<>());
    
    static KeyboardController of(long pointer) {
        KeyboardController controller = CONTROLLERS.get(pointer);
        if (controller != null) {
            controller.refCount.incrementAndGet();
            return controller;
        }
        controller = new KeyboardController(pointer);
        CONTROLLERS.put(pointer, controller);
        return controller;
    }
    
    private final AtomicInteger refCount = new AtomicInteger(1);

    private final long windowPointer;
    private final GLFWCharCallback callback, otherCallback;
    
    private final StringBuilder buffer1 = new StringBuilder(), buffer2 = new StringBuilder();
    private volatile boolean swap;

    private KeyboardController(long windowPointer) {
        this.windowPointer = windowPointer;
        this.callback = GLFWCharCallback.create(this::runCallback);
        this.otherCallback = GLFW.glfwSetCharCallback(windowPointer, callback);
    }
    
    private void runCallback(long window, int codePoint) {
        (swap ? buffer1 : buffer2).append(Character.toString(codePoint));
        if (otherCallback == null) {
            return;
        }
        otherCallback.invoke(window, codePoint);
    }
    
    public final long windowPointer() {
        return windowPointer;
    }

    public final String swap() {
        swap = !swap;
        StringBuilder buffer = swap ? buffer1 : buffer2;
        try {
            return buffer.toString();
        } finally {
            buffer.setLength(0);
        }
    }
    
    public final void release() {
        if (refCount.decrementAndGet() != 0) {
            return;
        }
        CONTROLLERS.remove(windowPointer);
        GLFW.glfwSetCharCallback(windowPointer, otherCallback);
        callback.close();
    }

}

package de.brickforceaurora.launcher.ui.clay.util;

import imgui.ImVec2;

public final class UIMath {

    private UIMath() {
        throw new UnsupportedOperationException();
    }

    public static float deg2rad(float degrees) {
        return (float) Math.toRadians(degrees % 360f);
    }

    public static float sin(float radians) {
        if (radians == 0f) {
            return 0f;
        }
        return (float) Math.sin(radians);
    }

    public static float cos(float radians) {
        if (radians == 0f) {
            return 1f;
        }
        return (float) Math.cos(radians);
    }

    public static float rotateX(float pointX, float pointY, float centerX, float width, float height, float cos, float sin) {
        return centerX + ((pointX - 0.5f) * width) * cos - ((pointY - 0.5f) * height) * sin;
    }

    public static float rotateY(float pointX, float pointY, float centerY, float width, float height, float cos, float sin) {
        return centerY + ((pointX - 0.5f) * width) * sin + ((pointY - 0.5f) * height) * cos;
    }

    public static float rotateX(ImVec2 point, float centerX, float width, float height, float cos, float sin) {
        return centerX + ((point.x - 0.5f) * width) * cos - ((point.y - 0.5f) * height) * sin;
    }

    public static float rotateY(ImVec2 point, float centerY, float width, float height, float cos, float sin) {
        return centerY + ((point.x - 0.5f) * width) * sin + ((point.y - 0.5f) * height) * cos;
    }

}

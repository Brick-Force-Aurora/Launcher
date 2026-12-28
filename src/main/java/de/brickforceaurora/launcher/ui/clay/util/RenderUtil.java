package de.brickforceaurora.launcher.ui.clay.util;

import static de.brickforceaurora.launcher.ui.clay.util.UIMath.*;

import de.brickforceaurora.launcher.TextureAtlas.ImTexture;
import imgui.ImDrawList;
import imgui.ImVec2;
import me.lauriichan.snowframe.util.color.SimpleColor;

public final class RenderUtil {

    private RenderUtil() {
        throw new UnsupportedOperationException();
    }

    public static void renderImage(final ImDrawList drawList, final float x, final float y, final float width, final float height,
        final float aspect, final ImTexture texture, final SimpleColor color) {
        float scale;
        if (texture.aspect > aspect) {
            scale = height / texture.height;
        } else {
            scale = width / texture.width;
        }
        float resized = texture.width * scale;
        final float uvX = (resized - width) / 2f / resized;
        resized = texture.height * scale;
        final float uvY = (resized - height) / 2f / resized;
        drawList.addImage(texture.id, x, y, x + width, y + height, uvX, uvY, 1f - uvX, 1f - uvY, color.asABGR());
    }

    public static void drawLine(final ImDrawList drawList, final float startX, final float startY, final float endX, final float endY,
        float centerX, float centerY, float width, float height, float cos, float sin, int color, float thickness) {
        drawList.addLine(rotateX(startX, startY, centerX, width, height, cos, sin),
            rotateY(startX, startY, centerY, width, height, cos, sin), rotateX(endX, endY, centerX, width, height, cos, sin),
            rotateY(endX, endY, centerY, width, height, cos, sin), color, thickness);
    }

    public static void drawLine(final ImDrawList drawList, final ImVec2 start, ImVec2 end, float centerX, float centerY, float width,
        float height, float cos, float sin, int color, float thickness) {
        drawList.addLine(rotateX(start, centerX, width, height, cos, sin), rotateY(start, centerY, width, height, cos, sin),
            rotateX(end, centerX, width, height, cos, sin), rotateY(end, centerY, width, height, cos, sin), color, thickness);
    }

    public static void drawQuadFilled(final ImDrawList drawList, final ImVec2[] quad, final float centerX, final float centerY,
        final float width, final float height, final float cos, final float sin, final int color) {
        drawList.addQuadFilled(rotateX(quad[0], centerX, width, height, cos, sin), rotateY(quad[0], centerY, width, height, cos, sin),
            rotateX(quad[1], centerX, width, height, cos, sin), rotateY(quad[1], centerY, width, height, cos, sin),
            rotateX(quad[2], centerX, width, height, cos, sin), rotateY(quad[2], centerY, width, height, cos, sin),
            rotateX(quad[3], centerX, width, height, cos, sin), rotateY(quad[3], centerY, width, height, cos, sin), color);
    }

}

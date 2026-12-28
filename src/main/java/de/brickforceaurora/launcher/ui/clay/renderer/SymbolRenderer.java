package de.brickforceaurora.launcher.ui.clay.renderer;

import static de.brickforceaurora.launcher.ui.clay.util.UIMath.*;
import static de.brickforceaurora.launcher.ui.clay.util.RenderUtil.*;

import de.brickforceaurora.launcher.ui.clay.ElementRenderer;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import imgui.ImDrawList;
import imgui.ImVec2;
import me.lauriichan.clay4j.BoundingBox;
import me.lauriichan.clay4j.Element;
import me.lauriichan.snowframe.extension.Extension;

@Extension
public class SymbolRenderer extends ElementRenderer<Symbol> {

    private static final ImVec2[][] ARROW = {
        {
            new ImVec2(0f, 0f),
            new ImVec2(0.99f, 0.51f),
            new ImVec2(0.50f, 0.51f),
            new ImVec2(0f, 0.25f),
        },
        {
            new ImVec2(0f, 1f),
            new ImVec2(0f, 0.75f),
            new ImVec2(0.50f, 0.49f),
            new ImVec2(0.99f, 0.49f),
        }
    };

    private static final ImVec2[] SIMPLE_ARROW = {
        new ImVec2(0.25f, 0f),
        new ImVec2(0.75f, 0.5f),
        new ImVec2(0.25f, 1f)
    };

    private static final ImVec2[] CROSS = {
        new ImVec2(0f, 0f),
        new ImVec2(1f, 1f),
        new ImVec2(0f, 1f),
        new ImVec2(1f, 0f)
    };
    
    private static final ImVec2[] LINE = {
        new ImVec2(0.5f, 0f),
        new ImVec2(0.5f, 1f)
    };

    public SymbolRenderer() {
        super("symbol", Symbol.class);
    }

    @Override
    public void render(final ImDrawList drawList, final ImVec2 offset, final Element element, final BoundingBox bb, final Symbol data) {
        float centerX = offset.x + bb.x() + bb.width() * 0.5f;
        float centerY = offset.y + bb.y() + bb.height() * 0.5f;
        
        float radians = deg2rad(data.rotation());
        float cos = cos(radians);
        float sin = sin(radians);

        final int color = data.color().asABGR();
        
        switch (data.type()) {
        case ARROW -> {
            drawQuadFilled(drawList, ARROW[0], centerX, centerY, bb.width(), bb.height(), cos, sin, color);
            drawQuadFilled(drawList, ARROW[1], centerX, centerY, bb.width(), bb.height(), cos, sin, color);
        }
        case SIMPLE_ARROW -> {
            drawLine(drawList, SIMPLE_ARROW[0], SIMPLE_ARROW[1], centerX, centerY, bb.width(), bb.height(), cos, sin, color, data.thickness());
            drawLine(drawList, SIMPLE_ARROW[1], SIMPLE_ARROW[2], centerX, centerY, bb.width(), bb.height(), cos, sin, color, data.thickness());
        }
        case CROSS -> {
            drawLine(drawList, CROSS[0], CROSS[1], centerX, centerY, bb.width(), bb.height(), cos, sin, color, data.thickness());
            drawLine(drawList, CROSS[2], CROSS[3], centerX, centerY, bb.width(), bb.height(), cos, sin, color, data.thickness());
        }
        case LINE -> {
            drawLine(drawList, LINE[0], LINE[1], centerX, centerY, bb.width(), bb.height(), cos, sin, color, data.thickness());
        }
        default -> {}
        }
    }

}

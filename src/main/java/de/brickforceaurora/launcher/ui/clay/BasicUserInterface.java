package de.brickforceaurora.launcher.ui.clay;

import static de.brickforceaurora.launcher.ui.UIConstant.*;

import java.util.concurrent.TimeUnit;

import org.lwjgl.glfw.GLFW;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.Main;
import de.brickforceaurora.launcher.TextureAtlas;
import de.brickforceaurora.launcher.animation.Animation;
import de.brickforceaurora.launcher.animation.animator.IAnimationAnimator;
import de.brickforceaurora.launcher.animation.function.IAnimationFunction;
import de.brickforceaurora.launcher.animation.interpolator.IAnimationInterpolator;
import de.brickforceaurora.launcher.animation.property.PropBool;
import de.brickforceaurora.launcher.animation.trigger.DelegateTrigger;
import de.brickforceaurora.launcher.ui.RenderContext;
import de.brickforceaurora.launcher.ui.clay.config.Image;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import de.brickforceaurora.launcher.ui.clay.config.Symbol.SymbolType;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.snowframe.SnowFrame;
import me.lauriichan.snowframe.util.color.SimpleColor;

public abstract class BasicUserInterface extends AbstractUserInterface {

    protected final RenderContext renderContext;

    protected final SimpleColor exitColor = Constant.WHITE.duplicate();
    protected final PropBool exitHovered = new PropBool(false);

    private volatile float dragX, dragY;
    private volatile boolean dragging = false;

    public BasicUserInterface(String windowId, RenderManager renderManager, SnowFrame<?> snowFrame) {
        super(windowId, renderManager, snowFrame);
        this.renderContext = new RenderContext();

        renderContext.add(Animation.builder().trigger(new DelegateTrigger(exitHovered))
            .function(IAnimationFunction.fade().fadeIn(100, TimeUnit.MILLISECONDS).fadeOut(150, TimeUnit.MILLISECONDS))
            .animator(IAnimationAnimator.<SimpleColor>interpolation().interpolator(IAnimationInterpolator.of(exitColor))
                .start(Constant.WHITE).end(Constant.RED).build())
            .build());
    }

    @Override
    protected void updateState(LayoutContext layout, String typed, float deltaTime) {
        renderContext.tickAnimations();
        renderContext.update(layout, typed, deltaTime);
    }

    @Override
    protected final void createLayout(LayoutContext layout, float deltaTime) {
        beforeRoot(layout, deltaTime);
        Element.Builder builder = layout.newRoot();
        builder.layout().childGap(4).layoutDirection(LayoutDirection.TOP_TO_BOTTOM).padding(NO_PADDING).width(ISizing.fixed(layout.width()))
            .height(ISizing.fixed(layout.height())).childGap(0);
        try (Element root = builder.elementId("root").build()) {
            builder = root.newElement();
            builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(32f)).addConfigs(WINDOW_BG);
            try (Element titleBar = builder.elementId("titleBar").build()) {

                renderContext.actions(titleBar).action((ctx, _, element, _) -> {
                    if (dragging) {
                        if (ctx.pointerState().hasJustReleased()) {
                            dragging = false;
                            return;
                        }
                    } else if (!element.isHovered() || !ctx.pointerState().hasPressed()) {
                        return;
                    }
                    dragging = true;
                    final double[] cursorX = new double[1], cursorY = new double[1];
                    GLFW.glfwGetCursorPos(guiModule.windowPointer(), cursorX, cursorY);
                    if (ctx.pointerState().hasJustHappened()) {
                        dragX = (float) cursorX[0];
                        dragY = (float) cursorY[0];
                        return;
                    }
                    final int[] x = new int[1], y = new int[1];
                    GLFW.glfwGetWindowPos(guiModule.windowPointer(), x, y);
                    GLFW.glfwSetWindowPos(guiModule.windowPointer(), x[0] - (int) (dragX - cursorX[0]), y[0] - (int) (dragY - cursorY[0]));
                });

                builder = titleBar.newElement();
                builder.layout().width(ISizing.grow()).height(ISizing.percentage(1f)).padding(NO_PADDING);
                try (Element leftBar = builder.elementId(adaptId("titleBar_left")).build()) {
                    fillLeftTitleBar(layout, deltaTime, leftBar);
                }
                builder = titleBar.newElement();
                builder.layout().width(ISizing.percentage(0.2f)).height(ISizing.percentage(1f))
                    .padding(Padding.builder().all(0).right(4).build()).childVerticalAlignment(VAlignment.CENTER)
                    .childHorizontalAlignment(HAlignment.RIGHT).childGap(8);
                try (Element rightBar = builder.elementId(adaptId("titleBar_right")).build()) {
                    fillRightTitleBar(layout, deltaTime, rightBar);
                }
            }

            fillRoot(layout, deltaTime, root);
        }
        afterRoot(layout, deltaTime);
    }
    
    protected String adaptId(String elementId) {
        return windowId() + "_" + elementId;
    }

    protected void fillLeftTitleBar(LayoutContext layout, float deltaTime, Element titleBar) {
        Element.Builder builder = titleBar.newElement();
        builder.layout().height(ISizing.percentage(1f)).addConfigs(ONE_TO_ONE).addConfigs(new Image(TextureAtlas.LOGO)).build();
        builder.build().close();

        builder = titleBar.newElement();
        builder.layout().height(ISizing.percentage(1f)).addConfigs(Text.builder().text("Brick-Force").fontSize(28)
            .wrapMode(WrapMode.WRAP_NONE).font(FontWrapper.of(FontAtlas.NOTO_SANS_SEMI_BOLD)).build())
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
        builder.build().close();
    }

    protected void fillRightTitleBar(LayoutContext layout, float deltaTime, Element titleBar) {
        Element.Builder builder = titleBar.newElement();
        builder
            .layout().height(ISizing.percentage(0.6f)).addConfigs(Text.builder().text("v" + Main.version().toString()).fontSize(16)
                .wrapMode(WrapMode.WRAP_NONE).font(FontWrapper.of(FontAtlas.NOTO_SANS_NORMAL)).build())
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
        builder.build().close();

        builder = titleBar.newElement();
        builder.layout().height(ISizing.percentage(0.5f)).addConfigs(ONE_TO_ONE).addConfigs(new Symbol(SymbolType.CROSS, exitColor, 2f));
        renderContext.actions(builder).click(Main::shutdown).hovered(exitHovered::set).close();
    }

    protected abstract void fillRoot(LayoutContext layout, float deltaTime, Element root);
    
    protected void beforeRoot(LayoutContext layout, float deltaTime) {}
    
    protected void afterRoot(LayoutContext layout, float deltaTime) {}

}

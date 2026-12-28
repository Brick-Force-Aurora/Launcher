package de.brickforceaurora.launcher.installer;

import static de.brickforceaurora.launcher.ui.UIConstant.*;

import java.util.concurrent.TimeUnit;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.InstallerApp;
import de.brickforceaurora.launcher.Main;
import de.brickforceaurora.launcher.TextureAtlas;
import de.brickforceaurora.launcher.animation.Animation;
import de.brickforceaurora.launcher.animation.animator.IAnimationAnimator;
import de.brickforceaurora.launcher.animation.function.IAnimationFunction;
import de.brickforceaurora.launcher.animation.interpolator.IAnimationInterpolator;
import de.brickforceaurora.launcher.animation.property.PropBool;
import de.brickforceaurora.launcher.animation.property.PropFloat;
import de.brickforceaurora.launcher.animation.trigger.DelegateTrigger;
import de.brickforceaurora.launcher.ui.clay.BasicUserInterface;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Panorama;
import de.brickforceaurora.launcher.ui.clay.config.ProgressClip;
import de.brickforceaurora.launcher.ui.clay.config.Rectangle;
import de.brickforceaurora.launcher.ui.helper.Button;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.clay4j.IElementConfig.Clip;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.snowframe.util.color.SimpleColor;

public class InstallerUI extends BasicUserInterface {

    public final PropBool switchPanorama = new PropBool(true);

    private final PropBool transitionActive = new PropBool(false);
    private final PropFloat panoramaProgress = new PropFloat(0f);
    private final PropFloat transition = new PropFloat(0f);
    private volatile int currentPanoramaTexture, previousPanoramaTexture;

    // Installer UI

    private final Button cancelButton = Button.builder().width(ISizing.fixed(120f)).height(ISizing.percentage(1f)).action(Main::shutdown).build();
    private final Button backButton = Button.builder().width(ISizing.fixed(120f)).height(ISizing.percentage(1f)).build();
    private final Button nextButton = Button.builder().width(ISizing.fixed(120f)).height(ISizing.percentage(1f)).build();

    private volatile int configureStep = 0;
    private volatile boolean installing = false;

    public InstallerUI(final InstallerApp app) {
        super("Installer", app.renderManager(), app.snowFrame());

        renderContext.add(Animation.builder().trigger(new DelegateTrigger(switchPanorama)).repeating(true)
            .function(IAnimationFunction.fade().fadeIn(8, TimeUnit.SECONDS).fadeOut(125, TimeUnit.MILLISECONDS)).animator(IAnimationAnimator
                .<Float>interpolation().interpolator(IAnimationInterpolator.of(panoramaProgress)).start(0f).end(1f).build())
            .onRestart((_, regressing) -> {
                if (regressing) {
                    return;
                }
                final int current = currentPanoramaTexture;
                if (current + 1 == TextureAtlas.PANORAMA.textures.size()) {
                    currentPanoramaTexture = 0;
                } else {
                    currentPanoramaTexture = current + 1;
                }
                transitionActive.set(true);
            }).build());
        renderContext.add(Animation.builder().trigger(new DelegateTrigger(transitionActive)).regressionEnabled(false)
            .function(IAnimationFunction.fade().fadeIn(125, TimeUnit.MILLISECONDS))
            .animator(
                IAnimationAnimator.<Float>interpolation().interpolator(IAnimationInterpolator.of(transition)).start(0f).end(1f).build())
            .onDone((_, _) -> {
                transitionActive.set(false);
                previousPanoramaTexture = currentPanoramaTexture;
                transition.set(0f);
            }).build());

        cancelButton.setup(renderContext);
        backButton.setup(renderContext);
        nextButton.setup(renderContext);
    }

    @Override
    protected void fillRoot(LayoutContext layout, float deltaTime, Element root) {
        Element.Builder builder = root.newElement();
        builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow()).padding(new Padding(8)).addConfigs(WINDOW_BG)
            .addConfigs(new Panorama(TextureAtlas.PANORAMA, previousPanoramaTexture, currentPanoramaTexture, transition.get()))
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).childGap(8);
        try (Element panorama = builder.elementId("panorama").build()) {
            builder = panorama.newElement();
            builder.layout().height(ISizing.fixed(24f)).width(ISizing.fit(16f * 5, 16f * 9)).padding(NO_PADDING);
            try (Element panoramaNextProgress = builder.elementId("nextImage").build()) {
                builder = panoramaNextProgress.newElement();
                builder.layout().height(ISizing.fixed(18f)).width(ISizing.grow())
                    .addConfigs(Rectangle.bg(WINDOW_BG.color().duplicate().alpha(0.2f), 25f))
                    .addConfigs(Rectangle.hollow(SimpleColor.sRGB(1f, 1f, 1f, 0.6f), 25f, 1.5f)).padding(new Padding(5));
                try (Element progressNextBG = builder.build()) {
                    builder = progressNextBG.newElement();
                    builder.layout().height(ISizing.fit(8f)).width(ISizing.grow()).addConfigs(new ProgressClip(panoramaProgress.get(), 1f))
                        .addConfigs(Rectangle.filled(SimpleColor.sRGB(1f, 1f, 1f, 0.6f), 25f));
                    builder.build().close();
                }
            }

            builder = panorama.newElement();
            builder.layout().height(ISizing.grow()).width(ISizing.percentage(1f)).layoutDirection(LayoutDirection.TOP_TO_BOTTOM).childGap(0)
                .padding(Padding.builder().left(12).right(12).bottom(12).top(0).build());
            try (Element mainContainer = builder.build()) {
                builder = mainContainer.newElement();
                builder.layout().height(ISizing.grow()).width(ISizing.percentage(1f)).layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                    .childGap(4).padding(new Padding(8)).addConfigs(INSTALLER_PANEL_DARK).addConfigs(Clip.builder().vertical(true).build());
                try (Element main = builder.elementId("main").build()) {
                    // TODO: Render install steps
                }

                builder = mainContainer.newElement();
                builder.layout().height(ISizing.fixed(40f)).width(ISizing.percentage(1f)).padding(new Padding(8)).layoutDirection(LayoutDirection.LEFT_TO_RIGHT)
                    .childHorizontalAlignment(HAlignment.RIGHT).childVerticalAlignment(VAlignment.CENTER).childGap(8)
                    .addConfigs(INSTALLER_PANEL_FOOTER);
                try (Element footer = builder.build()) {
                    if (!installing) {
                        try (Element button = cancelButton.build(renderContext, footer)) {
                            builder = button.newElement();
                            builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                                .addConfigs(Text.builder().text("CANCEL")
                                    .lineHeightPercentage(Constant.CENTER_FONT_IN_LINE_HEIGHT_PERCENTAGE)
                                    .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(24).build())
                                .addConfigs(BUTTON_TXT_COLOR);
                            builder.build().close();
                        }

                        builder = footer.newElement();
                        builder.layout().width(ISizing.grow()).height(ISizing.percentage(1f));
                        builder.build().close();

                        if (configureStep != 0) {
                            try (Element button = backButton.build(renderContext, footer)) {
                                builder = button.newElement();
                                builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM).addConfigs(Text.builder().text("BACK")
                                    .lineHeightPercentage(Constant.CENTER_FONT_IN_LINE_HEIGHT_PERCENTAGE)
                                    .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(24).build())
                                    .addConfigs(BUTTON_TXT_COLOR);
                                builder.build().close();
                            }
                        }
                        try (Element button = nextButton.build(renderContext, footer)) {
                            builder = button.newElement();
                            builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                                .addConfigs(Text.builder().text(configureStep != 0 ? "INSTALL" : "NEXT")
                                    .lineHeightPercentage(Constant.CENTER_FONT_IN_LINE_HEIGHT_PERCENTAGE)
                                    .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(24).build())
                                .addConfigs(BUTTON_TXT_COLOR);
                            builder.build().close();
                        }
                    }

                }
            }
        }
    }

}

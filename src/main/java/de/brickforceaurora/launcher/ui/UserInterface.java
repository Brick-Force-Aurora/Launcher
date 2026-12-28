package de.brickforceaurora.launcher.ui;

import static de.brickforceaurora.launcher.ui.UIConstant.*;

import java.util.concurrent.TimeUnit;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.LauncherApp;
import de.brickforceaurora.launcher.Main;
import de.brickforceaurora.launcher.TextureAtlas;
import de.brickforceaurora.launcher.animation.Animation;
import de.brickforceaurora.launcher.animation.animator.IAnimationAnimator;
import de.brickforceaurora.launcher.animation.function.IAnimationFunction;
import de.brickforceaurora.launcher.animation.interpolator.IAnimationInterpolator;
import de.brickforceaurora.launcher.animation.property.PropBool;
import de.brickforceaurora.launcher.animation.property.PropFloat;
import de.brickforceaurora.launcher.animation.property.PropString;
import de.brickforceaurora.launcher.animation.trigger.DelegateTrigger;
import de.brickforceaurora.launcher.command.api.CommandHandler;
import de.brickforceaurora.launcher.config.UpdaterConfig;
import de.brickforceaurora.launcher.helper.UIActionHelper;
import de.brickforceaurora.launcher.ui.clay.BasicUserInterface;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Panorama;
import de.brickforceaurora.launcher.ui.clay.config.ProgressClip;
import de.brickforceaurora.launcher.ui.clay.config.Rectangle;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import de.brickforceaurora.launcher.ui.clay.config.TextSettings;
import de.brickforceaurora.launcher.ui.helper.Button;
import de.brickforceaurora.launcher.ui.imgui.ImGuiConsole;
import de.brickforceaurora.launcher.ui.settings.SettingsInterface;
import imgui.ImGui;
import imgui.flag.ImGuiKey;
import imgui.flag.ImGuiWindowFlags;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.snowframe.ConfigModule;
import me.lauriichan.snowframe.util.color.SimpleColor;

public class UserInterface extends BasicUserInterface {

    public final PropBool switchPanorama = new PropBool(true);

    private final PropBool showSettings = new PropBool(false);
    private final PropBool showConsole = new PropBool(false);

    private final PropBool transitionActive = new PropBool(false);
    private final PropFloat panoramaProgress = new PropFloat(0f);
    private final PropFloat transition = new PropFloat(0f);
    private volatile int currentPanoramaTexture, previousPanoramaTexture;

    public final PropBool newVersionAvailable = new PropBool(false);
    public final PropString newVersionText = new PropString("");
    public final PropFloat mainProgress = new PropFloat(0f);
    public final PropString mainText = new PropString("");
    private final TextSettings mainTextSettings = new TextSettings(Constant.TEXT_COLOR, TextSettings.Scroll.newDefault());

    private final Button startButton = Button.builder().action(UIActionHelper::startGame).padding(Padding.builder().all(4).left(8).build())
        .build();
    private final Button updateButton = Button.builder().width(ISizing.percentage(0.185f)).padding(NO_PADDING)
        .action(() -> UIActionHelper.runUpdate(false, true)).build();
    private final Button settingsButton = Button.builder().height(ISizing.percentage(0.5f)).padding(NO_PADDING)
        .actionInUI(showSettings::toggle).build();
    private final Button quitButton = Button.builder().height(ISizing.percentage(0.5f)).padding(NO_PADDING).actionInUI(Main::shutdown)
        .build();

    private final SettingsInterface settingsInterface = new SettingsInterface(renderContext);
    private final ImGuiConsole console = new ImGuiConsole();

    private final UpdaterConfig updaterConfig;

    public UserInterface(final LauncherApp app) {
        super("Launcher", app.renderManager(), app.snowFrame());
        this.updaterConfig = app.snowFrame().module(ConfigModule.class).manager().config(UpdaterConfig.class);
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

        startButton.setup(renderContext);
        updateButton.setup(renderContext);
        settingsButton.setup(renderContext);
        quitButton.setup(renderContext);

        console.font(FontAtlas.CONSOLE_FONT);
        console.logHistory(LauncherApp.LOG_HISTORY);
        console.commandHandler(CommandHandler.HANDLER);
    }

    @Override
    protected void updateState(final LayoutContext layout, String typed, final float deltaTime) {
        renderContext.tickAnimations();
        if (showSettings.get()) {
            settingsInterface.updateState(layout, deltaTime);
        }
        renderContext.update(layout, typed, deltaTime);

        if (ImGui.isKeyPressed(ImGuiKey.F1, false)) {
            showConsole.set(!showConsole.get());
        }
    }
    
    @Override
    protected void fillLeftTitleBar(LayoutContext layout, float deltaTime, Element titleBar) {
        super.fillLeftTitleBar(layout, deltaTime, titleBar);

        Element.Builder builder = titleBar.newElement();
        builder.layout().height(ISizing.percentage(1f))
            .addConfigs(Text.builder().text("(" + updaterConfig.productType().label() + ")").fontSize(26)
                .wrapMode(WrapMode.WRAP_NONE).font(FontWrapper.of(FontAtlas.NOTO_SANS_NORMAL)).build())
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
        builder.build().close();
    }

    @Override
    protected void fillRoot(LayoutContext layout, float deltaTime, Element root) {
        Element.Builder builder = root.newElement();
        builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow()).padding(NO_PADDING).addConfigs(WINDOW_BG)
            .addConfigs(new Panorama(TextureAtlas.PANORAMA, previousPanoramaTexture, currentPanoramaTexture, transition.get()))
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).childGap(0);
        try (Element panorama = builder.elementId("panorama").build()) {

            builder = panorama.newElement();
            builder.layout().height(ISizing.fixed(24f)).width(ISizing.fit(16f * 5, 16f * 9)).padding(new Padding(8));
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
            builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow());
            builder.build().close();

            if (newVersionAvailable.get()) {
                builder = panorama.newElement();
                builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(32f)).childGap(8)
                    .padding(Padding.builder().left(8).right(8).top(4).bottom(4).build()).childHorizontalAlignment(HAlignment.LEFT)
                    .childVerticalAlignment(VAlignment.CENTER)
                    .addConfigs(Rectangle.bg(Constant.WINDOW_BACKGROUND_COLOR.duplicate().alpha(0.6f), 0f));
                try (Element updateInfo = builder.build()) {
                    builder = updateInfo.newElement();
                    builder.layout().width(ISizing.percentage(0.815f)).height(ISizing.fixed(28f))
                        .addConfigs(Text.builder().text(newVersionText.get()).font(FontWrapper.of(FontAtlas.NOTO_SANS_SEMI_BOLD))
                            .alignment(HAlignment.LEFT).wrapMode(WrapMode.WRAP_NONE).fontSize(18).lineHeight(24).build())
                        .layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                    builder.build().close();

                    if (!showSettings.get()) {
                        try (Element updateBtn = updateButton.build(renderContext, updateInfo)) {
                            builder = updateBtn.newElement();
                            builder.layout()
                                .addConfigs(Text.builder().text("UPDATE").font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD))
                                    .wrapMode(WrapMode.WRAP_NONE).fontSize(24).build())
                                .addConfigs(BUTTON_TXT_COLOR).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                            builder.build().close();
                        }
                    }
                }
            }

            builder = panorama.newElement();
            builder.layout().width(ISizing.percentage(1f)).height(ISizing.fit(80f)).padding(NO_PADDING).childGap(0);
            try (Element controlBar = builder.elementId("controlBar").build()) {
                builder = controlBar.newElement();
                builder.layout().width(ISizing.percentage(0.6f)).height(ISizing.percentage(1f))
                    .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).childHorizontalAlignment(HAlignment.CENTER).addConfigs(PANEL_LIGHT)
                    .padding(new Padding(8)).childGap(4);
                try (Element progress = builder.elementId("progressBar").build()) {

                    builder = progress.newElement();
                    builder.layout().width(ISizing.percentage(1f)).height(ISizing.percentage(0.35f))
                        .addConfigs(Text.builder().text(mainText.get()).font(FontWrapper.of(FontAtlas.NOTO_SANS_NORMAL))
                            .alignment(HAlignment.CENTER).wrapMode(WrapMode.WRAP_NONE).fontSize(18).build())
                        .addConfigs(mainTextSettings).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                    builder.build().close();

                    builder = progress.newElement();
                    builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow())
                        .addConfigs(Rectangle.bg(Constant.PROGRESS_BAR_FILL_EMPTY_COLOR, 5f))
                        .addConfigs(Rectangle.hollow(Constant.PROGRESS_BAR_COLOR, 5f, 2f)).padding(new Padding(2));
                    try (Element mainPorgress = builder.build()) {

                        builder = mainPorgress.newElement();
                        builder.layout().height(ISizing.percentage(1f)).width(ISizing.percentage(1f))
                            .addConfigs(new ProgressClip(mainProgress.get(), 1f))
                            .addConfigs(Rectangle.filled(Constant.PROGRESS_BAR_FILL_COLOR, 5f));
                        builder.build().close();

                    }

                }

                builder = controlBar.newElement();
                builder.layout().width(ISizing.grow()).height(ISizing.percentage(1f)).addConfigs(PANEL_DARK).padding(new Padding(8));
                try (Element start = builder.elementId("start").build()) {
                    try (Element startBtn = startButton.build(renderContext, start,
                        btnBuilder -> btnBuilder.layout().childGap(6).childVerticalAlignment(VAlignment.CENTER))) {
                        builder = startBtn.newElement();
                        builder.layout().width(ISizing.percentage(0.7f)).height(ISizing.percentage(0.675f))
                            .addConfigs(Text.builder().text("START").font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD))
                                .alignment(HAlignment.CENTER).wrapMode(WrapMode.WRAP_NONE).fontSize(36).build())
                            .addConfigs(BUTTON_TXT_COLOR).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                        builder.build().close();

                        builder = startBtn.newElement();
                        builder.layout().height(ISizing.percentage(0.6f)).width(ISizing.percentage(0.125f))
                            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                            .padding(Padding.builder().top(2).left(0).right(0).bottom(0).build());
                        try (Element symbolParent = builder.build()) {
                            builder = symbolParent.newElement();
                            builder.layout().height(ISizing.percentage(1f)).width(ISizing.percentage(1f))
                                .addConfigs(new Symbol(Symbol.SymbolType.ARROW, Constant.BUTTON_TEXT_COLOR))
                                .layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                            builder.build().close();
                        }
                    }
                }

                builder = controlBar.newElement();
                builder.layout().width(ISizing.grow()).height(ISizing.percentage(1f)).layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                    .addConfigs(PANEL_DARK).padding(new Padding(8)).childGap(8);
                try (Element settingsQuit = builder.elementId("settingsQuit").build()) {
                    try (Element settingsBtn = settingsButton.build(renderContext, settingsQuit)) {
                        builder = settingsBtn.newElement();
                        builder.layout()
                            .addConfigs(Text.builder().text("SETTINGS").font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD))
                                .wrapMode(WrapMode.WRAP_NONE).fontSize(24).lineHeightPercentage(0.85f).build())
                            .addConfigs(BUTTON_TXT_COLOR).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                        builder.build().close();
                    }
                    try (Element quitBtn = quitButton.build(renderContext, settingsQuit)) {
                        builder = quitBtn.newElement();
                        builder.layout()
                            .addConfigs(Text.builder().text("QUIT").font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD))
                                .wrapMode(WrapMode.WRAP_NONE).fontSize(24).lineHeightPercentage(0.85f).build())
                            .addConfigs(BUTTON_TXT_COLOR).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                        builder.build().close();
                    }
                }
            }

            builder = panorama.newElement();
            builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow(0f, 32f));
            builder.build().close();
        }
    }

    @Override
    protected void afterRoot(LayoutContext layout, float deltaTime) {
        if (showSettings.get()) {
            settingsInterface.createLayout(layout, deltaTime);
        }
    }

    @Override
    protected void additionalRender(float deltaTime) {
        if (showConsole.get()) {
            ImGui.setNextWindowSize(windowSize.x, windowSize.y);
            ImGui.begin("Launcher Console", ImGuiWindowFlags.NoSavedSettings | ImGuiWindowFlags.NoResize);
            console.render();
            ImGui.end();
        }
    }

    public SettingsInterface settingsInterface() {
        return settingsInterface;
    }

}

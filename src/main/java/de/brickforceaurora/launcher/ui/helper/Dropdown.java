package de.brickforceaurora.launcher.ui.helper;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.LauncherApp;
import de.brickforceaurora.launcher.animation.Animation;
import de.brickforceaurora.launcher.animation.animator.IAnimationAnimator;
import de.brickforceaurora.launcher.animation.function.IAnimationFunction;
import de.brickforceaurora.launcher.animation.interpolator.IAnimationInterpolator;
import de.brickforceaurora.launcher.animation.property.PropBool;
import de.brickforceaurora.launcher.animation.property.PropFloat;
import de.brickforceaurora.launcher.animation.property.PropInt;
import de.brickforceaurora.launcher.animation.trigger.DelegateTrigger;
import de.brickforceaurora.launcher.ui.RenderContext;
import de.brickforceaurora.launcher.ui.UIConstant;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Rectangle;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import de.brickforceaurora.launcher.ui.clay.config.Symbol.SymbolType;
import de.brickforceaurora.launcher.ui.clay.config.TextSettings;
import imgui.ImFont;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.IElementConfig.Floating;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Floating.AttachPointType;
import me.lauriichan.clay4j.IElementConfig.Floating.AttachToElement;
import me.lauriichan.clay4j.IElementConfig.Floating.ClipToElement;
import me.lauriichan.clay4j.IElementConfig.Floating.PointerCaptureMode;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.snowframe.util.color.SimpleColor;

public class Dropdown {

    public static Builder builder() {
        return new Builder();
    }

    public static Builder builder(String... entries) {
        return new Builder().entries(entries);
    }

    private final PropBool hovered = new PropBool(), open = new PropBool();
    private final PropFloat arrowRotation = new PropFloat(90f);

    private final PropInt indexHovered = new PropInt(-1);

    private final String elementId;

    private final ISizing width, height;
    private final ImFont font, popupFont;
    private final float rounding, fontSize;
    private final int entryGap;
    private final Padding padding;

    private final TextSettings textBoxSettings, popupSettings;

    private final SimpleColor background, borderColor;

    private final SimpleColor border, borderHighlight;
    private final SimpleColor popupBackground, popupHighlight;

    private final PropInt indexSelected = new PropInt(0);
    private final IntConsumer action;

    private final ObjectArrayList<String> entries = new ObjectArrayList<>();
    
    private boolean shouldClose = false;

    private Dropdown(final String elementId, final IntConsumer action, final ISizing width, final ISizing height, ImFont font, ImFont popupFont,
        final float rounding, final float fontSize, final int entryGap, final Padding padding, final TextSettings textBoxSettings,
        final TextSettings popupSettings, final SimpleColor background, final SimpleColor border, final SimpleColor borderHighlight,
        final SimpleColor popupBackground, final SimpleColor popupHighlight) {
        this.elementId = elementId;
        this.action = action;
        this.width = width;
        this.height = height;
        this.font = font;
        this.popupFont = popupFont;
        this.rounding = rounding;
        this.fontSize = fontSize;
        this.entryGap = entryGap;
        this.padding = padding;
        this.textBoxSettings = textBoxSettings;
        this.popupSettings = popupSettings;
        this.background = background;
        this.borderColor = border.duplicate();
        this.border = border;
        this.borderHighlight = borderHighlight;
        this.popupBackground = popupBackground;
        this.popupHighlight = popupHighlight;
    }
    
    public int selected() {
        return indexSelected.get();
    }
    
    public void select(int index, boolean notify) {
        if (index < 0 || index >= entries.size()) {
            index = -1;
        }
        if (indexSelected.get() == index) {
            return;
        }
        indexSelected.set(index);
        if (notify && action != null) {
            action.accept(index);
        }
    }

    public Dropdown setup(final RenderContext context) {
        context.add(Animation.builder().trigger(new DelegateTrigger(open))
            .function(IAnimationFunction.immediate())
            .animators(new IAnimationAnimator[] {
                IAnimationAnimator.<SimpleColor>interpolation().interpolator(IAnimationInterpolator.of(borderColor)).start(border)
                    .end(borderHighlight).build()
            }).build());
        context.add(Animation.builder().trigger(new DelegateTrigger(open))
            .function(IAnimationFunction.ease().easeIn(225, TimeUnit.MILLISECONDS).easeOut(150, TimeUnit.MILLISECONDS))
            .animators(new IAnimationAnimator[] {
                IAnimationAnimator.<Float>interpolation().interpolator(IAnimationInterpolator.of(arrowRotation)).start(90f).end(-90f)
                    .build()
            }).build());
        return this;
    }

    public Dropdown entries(String... entries) {
        this.entries.clear();
        if (entries == null || entries.length == 0) {
            return this;
        }
        for (String entry : entries) {
            if (this.entries.contains(entry)) {
                continue;
            }
            this.entries.add(entry);
        }
        return this;
    }

    public Element build(final RenderContext context, final Element parent) {
        return build(context, parent, null);
    }

    public Element build(final RenderContext context, final Element parent, final Consumer<Element.Builder> styler) {
        Element.Builder builder = parent.newElement();
        if (elementId != null) {
            builder.elementId(elementId);
        }
        builder.layout().width(width).height(height).padding(padding).layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
            .childHorizontalAlignment(HAlignment.LEFT).addConfigs(Rectangle.bg(background, rounding))
            .addConfigs(Rectangle.hollow(borderColor, rounding));
        if (styler != null) {
            styler.accept(builder);
        }
        final Element element = builder.build();
        context.actions(element).hoveredDown(hovered::set).click(() -> {
            if (shouldClose) {
                open.set(false);
                shouldClose = false;
                return;
            }
            if (open.get()) {
                shouldClose = true;
            }
        });

        int currentIndex = indexSelected.get();
        if (currentIndex >= 0 && currentIndex < entries.size()) {
            String text = entries.get(currentIndex);
            builder = element.newElement();
            builder.layout().width(ISizing.percentage(1f)).height(ISizing.percentage(1f)).layoutDirection(LayoutDirection.LEFT_TO_RIGHT)
                .childHorizontalAlignment(HAlignment.LEFT).childVerticalAlignment(VAlignment.CENTER).padding(UIConstant.NO_PADDING);
            try (Element container = builder.build()) {
                builder = container.newElement();
                builder.layout().width(ISizing.percentage(0.95f)).height(ISizing.percentage(1f))
                    .addConfigs(Text.builder().text(text).font(FontWrapper.of(font)).fontSize(fontSize).build())
                    .addConfigs(textBoxSettings);
                builder.build().close();

                builder = container.newElement();
                builder.layout().height(ISizing.fixed(16f)).addConfigs(UIConstant.ONE_TO_ONE)
                    .addConfigs(new Symbol(SymbolType.SIMPLE_ARROW, textBoxSettings.color(), 1.5f, arrowRotation.get()));
                builder.build().close();
            }
        }

        if ((hovered.get() || open.get()) && !entries.isEmpty()) {
            open.set(true);
            menu(context, element);
        }
        return element;
    }

    private void menu(final RenderContext context, final Element button) {
        Floating floating = Floating.builder().zIndex(1).attachTo(AttachToElement.ATTACH_TO_PARENT).parent(AttachPointType.BOTTOM_LEFT)
            .element(AttachPointType.TOP_LEFT).captureMode(PointerCaptureMode.CAPTURE).clipTo(ClipToElement.NONE).build();

        Element.Builder builder = button.newElement();
        builder.layout().width(ISizing.fixed(240f)).height(ISizing.grow()).padding(padding).childGap(entryGap)
            .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).addConfigs(floating).addConfigs(Rectangle.filled(popupBackground));
        try (final Element menu = context.actions(builder).action((layout, _, element, _) -> {
            if (layout.pointerState().hasJustReleased() && !element.isHovered() && !button.isHovered()) {
                open.set(false);
                shouldClose = false;
            }
        }).done()) {
            int selected = this.indexHovered.get();
            String text;
            for (int i = 0; i < entries.size(); i++) {
                int current = i;
                text = entries.get(i);
                builder = menu.newElement();
                builder.layout().width(ISizing.percentage(1f)).height(ISizing.fit()).layoutDirection(LayoutDirection.LEFT_TO_RIGHT)
                    .childHorizontalAlignment(HAlignment.LEFT).childVerticalAlignment(VAlignment.CENTER)
                    .addConfigs(Rectangle.bg(selected == i ? popupHighlight : popupBackground));
                try (final Element item = context.actions(builder).action((layout, _, element, _) -> {
                    if (element.isHovered()) {
                        indexHovered.set(current);
                        if (layout.pointerState().hasJustReleased()) {
                            open.set(false);
                            shouldClose = false;
                            if (indexSelected.get() != current) {
                                indexSelected.set(current);
                                if (action != null) {
                                    action.accept(indexSelected.get());
                                }
                            }
                        }
                    }
                }).done()) {
                    builder = item.newElement();
                    builder.layout().width(width).height(ISizing.fit())
                        .addConfigs(Text.builder().text(text).font(FontWrapper.of(popupFont)).fontSize(fontSize).build())
                        .addConfigs(popupSettings);
                    builder.build().close();
                }
            }
        }
    }

    /*
     * Builder to the bottom
     */

    public static class Builder {

        private String elementId;

        private ISizing width = ISizing.percentage(1f), height = ISizing.percentage(1f);
        private float rounding = 5f, fontSize = Text.DEFAULT_FONT_SIZE;
        private int entryGap = 4;
        private Padding padding = new Padding(4);

        private TextSettings textBoxSettings = UIConstant.TXT_COLOR, popupSettings = UIConstant.BUTTON_TXT_COLOR;
        private ImFont font = FontAtlas.NOTO_SANS_NORMAL, popupFont = FontAtlas.NOTO_SANS_EXTRA_BOLD;

        private SimpleColor background = Constant.TEXTBOX_COLOR, border = Constant.TEXTBOX_BORDER_COLOR,
            borderHighlight = Constant.BUTTON_SHADOW_COLOR, popupBackground = Constant.BUTTON_SHADOW_COLOR,
            popupHighlight = Constant.BUTTON_HIGHLIGHT_COLOR;

        private IntConsumer action;

        private String[] entries;

        private Builder() {}

        public ISizing width() {
            return width;
        }

        public Builder width(final ISizing width) {
            this.width = Objects.requireNonNull(width);
            return this;
        }

        public ISizing height() {
            return height;
        }

        public Builder height(final ISizing height) {
            this.height = Objects.requireNonNull(height);
            return this;
        }

        public ImFont font() {
            return font;
        }

        public Builder font(final ImFont font) {
            this.font = Objects.requireNonNull(font);
            return this;
        }

        public ImFont popupFont() {
            return popupFont;
        }

        public Builder popupFont(final ImFont popupFont) {
            this.popupFont = Objects.requireNonNull(font);
            return this;
        }

        public float rounding() {
            return rounding;
        }

        public Builder rounding(final float rounding) {
            this.rounding = Math.max(rounding, 0f);
            return this;
        }

        public float fontSize() {
            return fontSize;
        }

        public Builder fontSize(final float fontSize) {
            this.fontSize = Math.max(fontSize, 0f);
            return this;
        }

        public int entryGap() {
            return entryGap;
        }

        public Builder entryGap(final int entryGap) {
            this.entryGap = Math.max(entryGap, 0);
            return this;
        }

        public Padding padding() {
            return padding;
        }

        public Builder padding(final Padding padding) {
            this.padding = Objects.requireNonNull(padding);
            return this;
        }

        public TextSettings textBoxSettings() {
            return textBoxSettings;
        }

        public Builder textBoxSettings(final TextSettings textBoxSettings) {
            this.textBoxSettings = Objects.requireNonNull(textBoxSettings);
            return this;
        }

        public TextSettings popupSettings() {
            return popupSettings;
        }

        public Builder popupSettings(final TextSettings popupSettings) {
            this.popupSettings = Objects.requireNonNull(popupSettings);
            return this;
        }

        public SimpleColor background() {
            return background;
        }

        public Builder background(final SimpleColor background) {
            this.background = Objects.requireNonNull(background);
            return this;
        }

        public SimpleColor border() {
            return border;
        }

        public Builder border(final SimpleColor border) {
            this.border = Objects.requireNonNull(border);
            return this;
        }

        public SimpleColor borderHighlight() {
            return borderHighlight;
        }

        public Builder borderHighlight(final SimpleColor borderHighlight) {
            this.borderHighlight = Objects.requireNonNull(borderHighlight);
            return this;
        }

        public SimpleColor popupBackground() {
            return popupBackground;
        }

        public Builder popupBackground(final SimpleColor popupBackground) {
            this.popupBackground = Objects.requireNonNull(popupBackground);
            return this;
        }

        public SimpleColor popupHighlight() {
            return popupHighlight;
        }

        public Builder popupHighlight(final SimpleColor popupHighlight) {
            this.popupHighlight = Objects.requireNonNull(popupHighlight);
            return this;
        }

        public String[] entries() {
            return entries;
        }

        public Builder entries(final String... entries) {
            this.entries = entries == null || entries.length == 0 ? null : entries;
            return this;
        }

        public IntConsumer action() {
            return action;
        }

        public Builder action(final IntConsumer action) {
            Objects.requireNonNull(action);
            this.action = (value) -> LauncherApp.SCHEDULER.submit(() -> action.accept(value));
            return this;
        }

        public Builder actionInUI(final IntConsumer action) {
            this.action = Objects.requireNonNull(action);
            return this;
        }

        public String elementId() {
            return elementId;
        }

        public Builder elementId(final String elementId) {
            this.elementId = Objects.requireNonNull(elementId);
            return this;
        }

        public Dropdown build() {
            return new Dropdown(elementId, action, width, height, font, popupFont, rounding, fontSize, entryGap, padding, textBoxSettings,
                popupSettings, background, border, borderHighlight, popupBackground, popupHighlight).entries(entries);
        }

    }

}

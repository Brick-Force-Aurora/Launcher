package de.brickforceaurora.launcher.ui.helper;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.LauncherApp;
import de.brickforceaurora.launcher.animation.Animation;
import de.brickforceaurora.launcher.animation.animator.IAnimationAnimator;
import de.brickforceaurora.launcher.animation.function.IAnimationFunction;
import de.brickforceaurora.launcher.animation.interpolator.IAnimationInterpolator;
import de.brickforceaurora.launcher.animation.property.PropBool;
import de.brickforceaurora.launcher.animation.property.PropInt;
import de.brickforceaurora.launcher.animation.property.PropString;
import de.brickforceaurora.launcher.animation.trigger.DelegateTrigger;
import de.brickforceaurora.launcher.ui.RenderContext;
import de.brickforceaurora.launcher.ui.UIConstant;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Rectangle;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import de.brickforceaurora.launcher.ui.clay.config.Symbol.SymbolType;
import de.brickforceaurora.launcher.ui.clay.config.TextSettings;
import imgui.ImFont;
import imgui.ImGui;
import imgui.flag.ImGuiKey;
import it.unimi.dsi.fastutil.chars.CharPredicate;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.IElementConfig.Clip;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.snowframe.util.color.SimpleColor;

public class TextField {

    private static final AtomicInteger FIELD_ID = new AtomicInteger();

    public static Builder builder() {
        return new Builder();
    }

    private final String elementId, clipElementId;

    private final ISizing width, height;
    private final ImFont font;
    private final float rounding, fontSize;
    private final Padding padding;

    private final TextSettings textSettings, textSettingsNoScroll, placeholderSettings;
    private final SimpleColor background, border, borderHighlight, invisibleCaret;
    private final SimpleColor borderColor, caretColor;

    private final CharPredicate charFilter;
    private final Consumer<String> onSubmit;

    private final PropBool focused = new PropBool(false);

    private final StringBuilder content = new StringBuilder();
    private final PropString placeholder = new PropString("");
    private final PropInt maxLength = new PropInt(0), cursor = new PropInt(0);

    private volatile int scrollCursor = 0;
    private volatile float scrollOffset = 0f;

    public TextField(String elementId, ISizing width, ISizing height, ImFont font, float rounding, float fontSize, Padding padding,
        TextSettings textSettings, TextSettings placeholderSettings, SimpleColor background, SimpleColor border,
        SimpleColor borderHighlight, CharPredicate charFilter, Consumer<String> onSubmit) {
        this.elementId = elementId == null ? "textfield_" + FIELD_ID.getAndIncrement() : elementId;
        this.clipElementId = this.elementId + "_textclip";
        this.width = width;
        this.height = height;
        this.font = font;
        this.rounding = rounding;
        this.fontSize = fontSize;
        this.padding = padding;
        this.textSettings = textSettings;
        this.textSettingsNoScroll = textSettings.scroll() != null ? new TextSettings(textSettings.color()) : textSettings;
        this.invisibleCaret = textSettings.color().duplicate().alpha(0d);
        this.caretColor = invisibleCaret.duplicate();
        this.placeholderSettings = placeholderSettings;
        this.background = background;
        this.border = border;
        this.borderColor = border.duplicate();
        this.borderHighlight = borderHighlight;
        this.charFilter = charFilter;
        this.onSubmit = onSubmit;
    }

    public int maxLength() {
        return maxLength.get();
    }

    public void maxLength(int maxLength) {
        this.maxLength.set(maxLength < 0 ? 0 : maxLength);
    }

    public String text() {
        return content.toString();
    }

    public void text(String text) {
        text = (text == null ? "" : text.replaceAll("\\s+", " "));
        int maxLength = this.maxLength.get();
        if (maxLength != 0 && text.length() > maxLength) {
            text = text.substring(0, maxLength);
        }
        content.setLength(0);
        content.append(text);
        cursor(cursor.get());
    }

    public String placeholderText() {
        return placeholder.get();
    }

    public void placeholderText(String text) {
        placeholder.set(text == null ? "" : text.replaceAll("\\s+", " "));
    }

    public int cursor() {
        return cursor.get();
    }

    public void cursor(int cursor) {
        this.cursor.set(Math.clamp(cursor, 0, content.length()));
    }

    public TextField setup(final RenderContext context) {
        context.add(Animation.builder().trigger(new DelegateTrigger(focused)).function(IAnimationFunction.immediate())
            .animators(new IAnimationAnimator[] {
                IAnimationAnimator.<SimpleColor>interpolation().interpolator(IAnimationInterpolator.of(borderColor)).start(border)
                    .end(borderHighlight).build()
            }).build());
        context.add(Animation.builder().trigger(new DelegateTrigger(focused)).repeating(true)
            .function(IAnimationFunction.blink(500, TimeUnit.MILLISECONDS)).animators(new IAnimationAnimator[] {
                IAnimationAnimator.<SimpleColor>interpolation().interpolator(IAnimationInterpolator.of(caretColor)).start(invisibleCaret)
                    .end(textSettings.color()).build()
            }).build());

        return this;
    }

    public Element build(final RenderContext context, final Element parent) {
        return build(context, parent, null);
    }

    public Element build(final RenderContext context, final Element parent, final Consumer<Element.Builder> styler) {
        Element.Builder builder = parent.newElement().elementId(elementId);
        builder.layout().width(width).height(height).padding(padding).layoutDirection(LayoutDirection.LEFT_TO_RIGHT)
            .childHorizontalAlignment(HAlignment.LEFT).addConfigs(Rectangle.bg(background, rounding))
            .addConfigs(Rectangle.hollow(borderColor, rounding));
        if (styler != null) {
            styler.accept(builder);
        }
        final Element element = builder.build();
        context.actions(element).click((layout, elem) -> {
            if (!focused.get()) {
                scrollCursor = -1;
                scrollOffset = 0f;
                focused.set(true);
            }
            int cursor = findCursorIndex(layout.pointerX() - elem.boundingBox().x());
            this.cursor.set(cursor);
            updateScroll(elem, cursor);
        }).action((layout, typed, elem, _) -> {
            if (!focused.get()) {
                return;
            }
            type(typed);
            if (!elem.isHovered() && layout.pointerState().hasJustPressed()) {
                focused.set(false);
                return;
            }
            if (ImGui.isKeyPressed(ImGuiKey.Escape, false)) {
                focused.set(false);
                return;
            }
            if (ImGui.isKeyPressed(ImGuiKey.Enter, false) || ImGui.isKeyPressed(ImGuiKey.KeypadEnter, false)) {
                focused.set(false);
                if (onSubmit != null) {
                    onSubmit.accept(content.toString());
                }
                return;
            }

            if (ImGui.getIO().getKeyCtrl()) {
                if (ImGui.isKeyPressed(ImGuiKey.C, false)) {
                    ImGui.setClipboardText(content.toString());
                } else if (ImGui.isKeyPressed(ImGuiKey.V, false)) {
                    String clipboard = ImGui.getClipboardText();
                    if (clipboard != null && !clipboard.isBlank()) {
                        type(clipboard);
                    }
                }
            }

            int cursor = this.cursor.get();
            if (ImGui.isKeyPressed(ImGuiKey.Backspace, true) && cursor > 0) {
                content.deleteCharAt(--cursor);
                this.cursor.set(cursor);
            }
            if (ImGui.isKeyPressed(ImGuiKey.Delete, true) && cursor < content.length()) {
                content.deleteCharAt(cursor);
            }
            if (ImGui.isKeyPressed(ImGuiKey.LeftArrow, true) && cursor > 0) {
                this.cursor.set(--cursor);
            }
            if (ImGui.isKeyPressed(ImGuiKey.RightArrow, true) && cursor < content.length()) {
                this.cursor.set(++cursor);
            }
            if (ImGui.isKeyPressed(ImGuiKey.Home, false)) {
                this.cursor.set(cursor = 0);
            }
            if (ImGui.isKeyPressed(ImGuiKey.End, false)) {
                this.cursor.set(cursor = content.length());
            }
            updateScroll(elem, cursor);
        });

        builder = element.newElement().elementId(clipElementId);
        builder.layout().width(ISizing.percentage(1f)).height(ISizing.percentage(1f)).layoutDirection(LayoutDirection.LEFT_TO_RIGHT)
            .childHorizontalAlignment(HAlignment.LEFT).childVerticalAlignment(VAlignment.CENTER).padding(UIConstant.NO_PADDING)
            .addConfigs(Clip.builder().horizontal(true).xChildOffset(focused.get() ? -this.scrollOffset : 0f).build()).childGap(0);
        try (Element container = builder.build()) {
            drawFieldContent(container);
        }
        return element;
    }

    private void updateScroll(Element element, int cursor) {
        if (cursor == scrollCursor) {
            return;
        }
        float caretX = cursor == 0 ? 0f : font.calcTextSizeAX(fontSize, Float.MAX_VALUE, 0f, content.substring(0, cursor));
        float viewWidth = element.boundingBox().width() - (padding.left() + padding.right()) - 4f;
        if (viewWidth <= 0f) {
            scrollCursor = cursor;
            scrollOffset = 0;
            return;
        }
        float leftLimit = viewWidth * 0.5f;
        viewWidth *= 0.9f;
        scrollCursor = cursor;
        if (caretX - scrollOffset > viewWidth) {
            scrollOffset = caretX - viewWidth;
        } else if (caretX - scrollOffset < leftLimit) {
            scrollOffset = Math.max(0f, caretX - leftLimit);
        }
    }

    private void type(String text) {
        if (text.isEmpty()) {
            return;
        }
        text.chars().forEach(ch -> {
            if (Character.isISOControl(ch)) {
                return;
            }
            if (Character.isWhitespace(ch)) {
                ch = ' ';
            }
            if ((charFilter != null && !charFilter.test((char) ch)) || (maxLength.get() != 0 && content.length() >= maxLength.get())) {
                return;
            }
            int pos = cursor.get();
            content.insert(pos, (char) ch);
            cursor.set(pos + 1);
        });
    }

    private void drawFieldContent(Element container) {
        if (content.isEmpty()) {
            if (focused.get()) {
                drawCaret(container);
                return;
            }
        }
        if (!focused.get()) {
            drawDisplayText(container);
            return;
        }
        int cursor = this.cursor.get();
        if (cursor <= 0) {
            drawCaret(container);
            drawEditableText(container, content.toString());
            return;
        }
        if (cursor >= content.length()) {
            drawEditableText(container, content.toString());
            drawCaret(container);
            return;
        }
        String before = content.substring(0, cursor), after = content.substring(cursor);
        drawEditableText(container, before);
        drawCaret(container);
        drawEditableText(container, after);

    }

    private void drawDisplayText(Element container) {
        boolean usePlaceholder = content.isEmpty();
        Element.Builder builder = container.newElement();
        builder
            .layout().width(ISizing.percentage(1f)).addConfigs(Text.builder().text(usePlaceholder ? placeholder.get() : content.toString())
                .wrapMode(WrapMode.WRAP_NONE).font(FontWrapper.of(font)).fontSize(fontSize).build())
            .addConfigs(usePlaceholder ? placeholderSettings : textSettings);
        builder.build().close();
    }

    private void drawEditableText(Element container, String string) {
        Element.Builder builder = container.newElement();
        builder.layout()
            .addConfigs(Text.builder().text(string).wrapMode(WrapMode.WRAP_NONE).font(FontWrapper.of(font)).fontSize(fontSize).build())
            .addConfigs(textSettingsNoScroll);
        builder.build().close();
    }

    private void drawCaret(Element container) {
        Element.Builder builder = container.newElement();
        builder.layout().width(ISizing.fixed(2f)).height(ISizing.percentage(0.8f))
            .addConfigs(new Symbol(SymbolType.LINE, caretColor, 1.5f));
        builder.build().close();
    }

    private int findCursorIndex(final float relativeX) {
        if (content.isEmpty()) {
            return 0;
        }
        float scrollX = (textSettings.scroll() != null ? textSettings.scroll().scroll : 0f) + relativeX;
        if (scrollX <= 0f) {
            return 0;
        }
        String current = content.toString();
        float previous = 0f, width;
        for (int i = 1; i <= current.length(); i++) {
            width = font.calcTextSizeAX(fontSize, Float.MAX_VALUE, 0f, current.substring(0, i));
            if (scrollX < (previous + width) * 0.5f) {
                return i - 1;
            }
            previous = width;
        }
        return current.length();
    }

    public static class Builder {

        private String elementId;
        private ISizing width = ISizing.percentage(1f), height = ISizing.percentage(1f);
        private float rounding = 5f, fontSize = Text.DEFAULT_FONT_SIZE;
        private Padding padding = new Padding(4);

        private ImFont font = FontAtlas.NOTO_SANS_NORMAL;
        private TextSettings textSettings = UIConstant.TXT_COLOR, placeholderSettings = UIConstant.TXT_COLOR;

        private SimpleColor background = Constant.TEXTBOX_COLOR, border = Constant.TEXTBOX_BORDER_COLOR,
            borderHighlight = Constant.BUTTON_SHADOW_COLOR;

        private CharPredicate filter;
        private Consumer<String> action;

        private Builder() {}

        public ISizing width() {
            return width;
        }

        public Builder width(ISizing width) {
            this.width = Objects.requireNonNull(width);
            return this;
        }

        public ISizing height() {
            return height;
        }

        public Builder height(ISizing height) {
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

        public Padding padding() {
            return padding;
        }

        public Builder padding(final Padding padding) {
            this.padding = Objects.requireNonNull(padding);
            return this;
        }

        public TextSettings textSettings() {
            return textSettings;
        }

        public Builder textSettings(final TextSettings textSettings) {
            this.textSettings = Objects.requireNonNull(textSettings);
            return this;
        }

        public TextSettings placeholderSettings() {
            return placeholderSettings;
        }

        public Builder placeholderSettings(final TextSettings placeholderSettings) {
            this.placeholderSettings = Objects.requireNonNull(placeholderSettings);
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

        public Consumer<String> action() {
            return action;
        }

        public Builder action(final Consumer<String> action) {
            Objects.requireNonNull(action);
            this.action = (value) -> LauncherApp.SCHEDULER.submit(() -> action.accept(value));
            return this;
        }

        public Builder actionInUI(final Consumer<String> action) {
            this.action = Objects.requireNonNull(action);
            return this;
        }

        public CharPredicate filter() {
            return filter;
        }

        public Builder filter(CharPredicate filter) {
            this.filter = Objects.requireNonNull(filter);
            return this;
        }

        public String elementId() {
            return elementId;
        }

        public Builder elementId(final String elementId) {
            this.elementId = Objects.requireNonNull(elementId);
            return this;
        }

        public TextField build() {
            return new TextField(elementId, width, height, font, rounding, fontSize, padding, textSettings, placeholderSettings, background,
                border, borderHighlight, filter, action);
        }

    }

}

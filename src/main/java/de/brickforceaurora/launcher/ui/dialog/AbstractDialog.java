package de.brickforceaurora.launcher.ui.dialog;

import static de.brickforceaurora.launcher.ui.UIConstant.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.Main;
import de.brickforceaurora.launcher.ui.clay.BasicUserInterface;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Image;
import de.brickforceaurora.launcher.ui.clay.config.Symbol;
import de.brickforceaurora.launcher.ui.clay.config.Symbol.SymbolType;
import imgui.ImGui;
import imgui.ImGuiViewport;
import imgui.ImVec2;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.LayoutContext;

public abstract class AbstractDialog<V> extends BasicUserInterface {

    private final AtomicBoolean visible = new AtomicBoolean(false);
    private final AtomicReference<CompletableFuture<V>> reference = new AtomicReference<>();

    private final DialogManager dialogManager;

    public AbstractDialog() {
        this(320f, 240f);
    }

    public AbstractDialog(float width, float height) {
        var snowFrame = Main.snowFrame();
        super(UUID.randomUUID().toString(), snowFrame.app().renderManager(), snowFrame);
        this.dialogManager = snowFrame.app().dialogManager();
        closed.set(true);
        windowSize.set(width, height);
    }

    public final CompletableFuture<V> open() {
        if (!visible.compareAndSet(false, true)) {
            return reference.get();
        }
        CompletableFuture<V> future = new CompletableFuture<V>();
        reference.set(future);
        dialogManager.open(this);
        if (closed.get()) {
            closed.set(false);
        }
        return future;
    }

    public final void close() {
        if (!visible.compareAndSet(true, false)) {
            return;
        }
        dialogManager.closed(this);
        CompletableFuture<V> future = reference.get();
        if (future != null && !future.isDone()) {
            if (cancelOnNoValue()) {
                future.cancel(false);
            } else {
                future.complete(cancelValue());
            }
        }
        super.close();
    }

    protected final void close(V value) {
        if (!visible.compareAndSet(true, false)) {
            return;
        }
        dialogManager.closed(this);
        CompletableFuture<V> future = reference.get();
        if (future != null && !future.isDone()) {
            future.complete(value);
        }
        super.close();
    }

    @Override
    protected void onClose() {
        close();
    }

    protected Image titleImage() {
        return null;
    }

    protected String title() {
        return null;
    }
    
    protected boolean cancelOnNoValue() {
        return true;
    }
    
    protected V cancelValue() {
        return null;
    }

    @Override
    protected final void setupViewport() {}
    
    @Override
    protected void determineWindowPos() {
        if (viewport != null) {
            super.determineWindowPos();
            return;
        }
        ImGuiViewport main = ImGui.getMainViewport();
        ImVec2 center = main.getCenter();
        windowPos.set(center.x + windowSize.x * 0.5f, center.y + windowSize.y * 0.5f);
    }

    @Override
    protected void fillLeftTitleBar(LayoutContext layout, float deltaTime, Element titleBar) {
        Element.Builder builder;
        Image image = titleImage();
        if (image != null) {
            builder = titleBar.newElement();
            builder.layout().height(ISizing.percentage(1f)).addConfigs(ONE_TO_ONE).addConfigs(image).build();
            builder.build().close();

        }
        String title = title();
        if (title != null) {
            builder = titleBar.newElement();
            builder.layout().height(ISizing.percentage(1f)).addConfigs(Text.builder().text(title).fontSize(28).wrapMode(WrapMode.WRAP_NONE)
                .font(FontWrapper.of(FontAtlas.NOTO_SANS_SEMI_BOLD)).build()).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
            builder.build().close();
        }
    }

    @Override
    protected void fillRightTitleBar(LayoutContext layout, float deltaTime, Element titleBar) {
        Element.Builder builder = titleBar.newElement();
        builder.layout().height(ISizing.percentage(0.5f)).addConfigs(ONE_TO_ONE).addConfigs(new Symbol(SymbolType.CROSS, exitColor, 2f));
        renderContext.actions(builder).click(this::close).hovered(exitHovered::set).close();
    }

}

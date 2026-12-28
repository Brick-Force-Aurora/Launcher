package de.brickforceaurora.launcher.ui.settings;

import static de.brickforceaurora.launcher.ui.UIConstant.*;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import de.brickforceaurora.launcher.Constant;
import de.brickforceaurora.launcher.FontAtlas;
import de.brickforceaurora.launcher.GameData;
import de.brickforceaurora.launcher.LauncherApp;
import de.brickforceaurora.launcher.config.UpdaterConfig;
import de.brickforceaurora.launcher.config.common.ProductType;
import de.brickforceaurora.launcher.config.common.UpdaterType;
import de.brickforceaurora.launcher.helper.UIActionHelper;
import de.brickforceaurora.launcher.ui.RenderContext;
import de.brickforceaurora.launcher.ui.clay.FontWrapper;
import de.brickforceaurora.launcher.ui.clay.config.Rectangle;
import de.brickforceaurora.launcher.ui.helper.Button;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import it.unimi.dsi.fastutil.ints.Int2BooleanFunction;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.IElementConfig.Clip;
import me.lauriichan.clay4j.IElementConfig.Text;
import me.lauriichan.clay4j.IElementConfig.Text.WrapMode;
import me.lauriichan.clay4j.ISizing;
import me.lauriichan.clay4j.Layout.HAlignment;
import me.lauriichan.clay4j.Layout.LayoutDirection;
import me.lauriichan.clay4j.Layout.Padding;
import me.lauriichan.clay4j.Layout.VAlignment;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.snowframe.ConfigModule;
import me.lauriichan.snowframe.config.ConfigManager;

public final class SettingsInterface {

    private record Entry(String name, Setting setting) {}

    private final ObjectArrayList<Entry> entries = new ObjectArrayList<>();

    private final RenderContext renderContext;

    private final ConfigManager configManager;
    private final UpdaterConfig updaterConfig;

    private final Button saveButton, openFolderButton, checkForUpdates;

    public SettingsInterface(final RenderContext renderContext) {
        this.renderContext = renderContext;
        LauncherApp app = LauncherApp.get();
        this.configManager = app.snowFrame().module(ConfigModule.class).manager();
        this.updaterConfig = configManager.config(UpdaterConfig.class);
        createSettings();
        this.saveButton = Button.builder().action(() -> {
            for (final Entry entry : entries) {
                if (entry.setting() != null) {
                    if (entry.setting().apply()) {
                        for (final Entry ent : entries) {
                            if (ent.setting() != null) {
                                ent.setting().update();
                            }
                        }
                        break;
                    }
                }
            }
            configManager.save();
        }).width(ISizing.grow()).build().setup(renderContext);
        this.openFolderButton = Button.builder().action(() -> {
            try {
                Desktop.getDesktop().open(LauncherApp.get().appDirectory().toFile());
            } catch (IOException _) {
            }
        }).width(ISizing.grow()).build().setup(renderContext);
        this.checkForUpdates = Button.builder().action(() -> {
            LauncherApp.SCHEDULER.submit(() -> {
                if (app.platform().updateLauncher()) {
                    return;
                }
                UIActionHelper.runUpdate(false, false);
            });
        }).width(ISizing.grow()).build().setup(renderContext);
    }

    private void createSettings() {
        group("Updater");
        checkbox("Check for updates?", updaterConfig::checkForUpdates, updaterConfig::checkForUpdates);
        checkbox("Get experimental updates", updaterConfig::experimental, updaterConfig::experimental);
        checkbox("Automatically install updates", updaterConfig::automaticUpdate, updaterConfig::automaticUpdate);
        group("Game");
        if (updaterConfig.updaterType() == UpdaterType.SHINING_STAR) {
            dropdown("Game Client", Arrays.stream(ProductType.VALUES).map(ProductType::label).toArray(String[]::new),
                () -> updaterConfig.productType().ordinal(), (value) -> {
                    ProductType newType = ProductType.VALUES[value];
                    if (updaterConfig.productType() == newType) {
                        return false;
                    }
                    try {
                        GameData.STORE.save();
                    } catch (IOException e) {
                    }
                    updaterConfig.productType(newType);
                    updaterConfig.updateGameDirectory();
                    try {
                        GameData.STORE.reset();
                    } catch (IOException e) {
                    }
                    LauncherApp.SCHEDULER.submit(() -> UIActionHelper.runUpdate(true, false));
                    return true;
                });
        }
        dirBrowser("Location", updaterConfig.gameDirectory::get, (path) -> {
            if (!updaterConfig.gameDirectory(path) || !updaterConfig.checkForUpdates()) {
                return;
            }
            LauncherApp.SCHEDULER.submit(() -> UIActionHelper.runUpdate(false, false));
        });

    }

    /*
     * Settings creation helper
     */

    private void group(final String name) {
        entries.add(new Entry(name, null));
    }

    private void checkbox(final String name, final BooleanSupplier getter, final BooleanConsumer setter) {
        entries.add(new Entry(name, new BooleanSetting(getter, setter)));
    }

    //    private void checkboxFunc(final String name, final BooleanSupplier getter, final Boolean2BooleanFunction setter) {
    //        entries.add(new Entry(name, new BooleanSetting(getter, setter)));
    //    }

    private void dropdown(final String name, final String[] dropdownEntries, final IntSupplier getter, final Int2BooleanFunction setter) {
        entries.add(new Entry(name, new DropdownSetting(renderContext, dropdownEntries, getter, setter)));
    }

    private void dirBrowser(final String name, final Supplier<Path> getter, final Consumer<Path> setter) {
        entries.add(new Entry(name, new PathSetting(renderContext, true, getter, setter)));
    }

    /*
     * 
     */

    public void updateState(final LayoutContext layout, final float deltaTime) {}

    public void createLayout(final LayoutContext layout, final float deltaTime) {
        Element.Builder builder = layout.newRoot();
        builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM).padding(NO_PADDING).width(ISizing.fixed(layout.width()))
            .height(ISizing.fixed(layout.height())).childGap(4)
            .padding(Padding.builder().left((int) (layout.width() * 0.6f)).top(40 + 8).right(8).bottom(80 + 32 + 8).build());
        try (Element window = builder.elementId("settings_root").build()) {
            builder = window.newElement();
            builder.layout().childGap(4).width(ISizing.percentage(1f)).height(ISizing.percentage(1f))
                .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).addConfigs(Clip.builder().vertical(true).build())
                .addConfigs(Rectangle.bg(Constant.PROGRESS_BACKGROUND_COLOR.duplicate().alpha(0.85f), 12.5f))
                .addConfigs(Rectangle.hollow(Constant.BUTTON_PANEL_BACKGROUND_COLOR.duplicate().alpha(0.85f), 12.5f, 2.5f));
            try (Element root = builder.build()) {
                builder = root.newElement();
                builder.layout().width(ISizing.percentage(1f)).height(ISizing.grow()).childGap(6)
                    .layoutDirection(LayoutDirection.TOP_TO_BOTTOM).padding(NO_PADDING);
                try (Element tableParent = builder.build()) {
                    for (final Entry entry : entries) {
                        boolean belowLabel = entry.setting() != null && entry.setting().belowLabel();
                        float entrySize = 6f * (entry.setting() == null ? 4f : entry.setting().size());
                        builder = tableParent.newElement();
                        builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(belowLabel ? entrySize + 20f : entrySize))
                            .childVerticalAlignment(VAlignment.CENTER)
                            .layoutDirection(belowLabel ? LayoutDirection.TOP_TO_BOTTOM : LayoutDirection.LEFT_TO_RIGHT);
                        try (Element entryParent = builder.build()) {
                            if (entry.setting() == null) {
                                builder = entryParent.newElement();
                                builder.layout().width(ISizing.grow()).height(ISizing.percentage(1f))
                                    .layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                                    .addConfigs(Text.builder().text(entry.name().toUpperCase())
                                        .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).fontSize(22).build());
                                builder.build().close();
                                continue;
                            }
                            builder = entryParent.newElement();
                            builder.layout().width(ISizing.grow()).height(ISizing.fixed(20f)).layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                                .addConfigs(Text.builder().text(entry.name()).font(FontWrapper.of(FontAtlas.NOTO_SANS_MEDIUM)).fontSize(18)
                                    .build());
                            builder.build().close();

                            if (belowLabel) {
                                builder = entryParent.newElement();
                                builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(entrySize)).padding(NO_PADDING)
                                    .childHorizontalAlignment(HAlignment.LEFT).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                            } else {
                                builder = entryParent.newElement();
                                builder.layout().width(ISizing.grow()).height(ISizing.fixed(entrySize)).padding(NO_PADDING)
                                    .childHorizontalAlignment(HAlignment.RIGHT).layoutDirection(LayoutDirection.TOP_TO_BOTTOM);
                            }
                            try (Element element = builder.build()) {
                                entry.setting().create(renderContext, element);
                            }
                        }
                    }
                }
                builder = root.newElement();
                builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(32f)).padding(NO_PADDING);
                try (Element buttonRow1 = builder.build()) {
                    try (Element updatesBtn = checkForUpdates.build(renderContext, buttonRow1)) {
                        builder = updatesBtn.newElement();
                        builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                            .addConfigs(Text.builder().text("CHECK FOR UPDATES").lineHeightPercentage(0.85f)
                                .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(20).build())
                            .addConfigs(BUTTON_TXT_COLOR);
                        builder.build().close();
                    }
                }
                builder = root.newElement();
                builder.layout().width(ISizing.percentage(1f)).height(ISizing.fixed(32f)).padding(NO_PADDING);
                try (Element buttonRow2 = builder.build()) {
                    try (Element folderBtn = openFolderButton.build(renderContext, buttonRow2)) {
                        builder = folderBtn.newElement();
                        builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                            .addConfigs(Text.builder().text("OPEN FOLDER").lineHeightPercentage(0.85f)
                                .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(20).build())
                            .addConfigs(BUTTON_TXT_COLOR);
                        builder.build().close();
                    }
                    try (Element saveBtn = saveButton.build(renderContext, buttonRow2)) {
                        builder = saveBtn.newElement();
                        builder.layout().layoutDirection(LayoutDirection.TOP_TO_BOTTOM)
                            .addConfigs(Text.builder().text("APPLY & SAVE").lineHeightPercentage(0.85f)
                                .font(FontWrapper.of(FontAtlas.NOTO_SANS_EXTRA_BOLD)).wrapMode(WrapMode.WRAP_NONE).fontSize(20).build())
                            .addConfigs(BUTTON_TXT_COLOR);
                        builder.build().close();
                    }
                }
            }
        }
    }

}

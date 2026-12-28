package de.brickforceaurora.launcher.ui.settings;

import java.util.function.IntSupplier;

import de.brickforceaurora.launcher.ui.RenderContext;
import de.brickforceaurora.launcher.ui.helper.Dropdown;
import it.unimi.dsi.fastutil.ints.Int2BooleanFunction;
import me.lauriichan.clay4j.Element;

public class DropdownSetting extends Setting {

    private final IntSupplier getter;
    
    private final Int2BooleanFunction setter;
    
    private final Dropdown dropdown;

    public DropdownSetting(final RenderContext renderContext, String[] entries, final IntSupplier getter,
        final Int2BooleanFunction setter) {
        super(4f);
        this.getter = getter;
        this.setter = setter;
        this.dropdown = Dropdown.builder(entries).entryGap(0).build().setup(renderContext);
        update();
    }
    
    @Override
    protected boolean belowLabel() {
        return true;
    }

    @Override
    public void update() {
        dropdown.select(getter.getAsInt(), false);
    }

    @Override
    public boolean apply() {
        int value = getter.getAsInt();
        int newValue = dropdown.selected();
        if (newValue == -1 || newValue == value) {
            return false;
        }
        return setter.apply(newValue);
    }

    @Override
    protected void create(final RenderContext context, final Element parent) {
        dropdown.build(context, parent).close();
    }

}

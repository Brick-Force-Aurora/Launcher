package de.brickforceaurora.launcher.ui.dialog;

import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.LayoutContext;

public class TestDialog extends AbstractDialog<Void> {
    
    @Override
    protected boolean cancelOnNoValue() {
        return false;
    }

    @Override
    protected void fillRoot(LayoutContext layout, float deltaTime, Element root) {}

}

package de.brickforceaurora.launcher.installer;

import java.io.IOException;

import me.lauriichan.clay4j.Element;
import me.lauriichan.clay4j.LayoutContext;
import me.lauriichan.snowframe.extension.ExtensionPoint;
import me.lauriichan.snowframe.extension.IExtension;
import me.lauriichan.snowframe.util.attribute.Attributes;

@ExtensionPoint
public interface IInstallStep extends IExtension {

    String description();
    
    default boolean isConfigurable() {
        return false;
    }
    
    default void update(LayoutContext context, String typed, float deltaTime) {}
    
    default void render(LayoutContext context, Element main) {}
    
    default void nextPage(Attributes attributes) {}
    
    void run(Attributes attributes) throws IOException;
    
}

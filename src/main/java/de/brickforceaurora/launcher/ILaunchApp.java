package de.brickforceaurora.launcher;

import de.brickforceaurora.launcher.ui.clay.RenderManager;
import de.brickforceaurora.launcher.ui.dialog.DialogManager;
import me.lauriichan.snowframe.ISnowFrameApp;

public interface ILaunchApp<A extends ILaunchApp<A> & ISnowFrameApp<A>> extends ISnowFrameApp<A> {
    
    RenderManager renderManager();
    
    DialogManager dialogManager();
    
}

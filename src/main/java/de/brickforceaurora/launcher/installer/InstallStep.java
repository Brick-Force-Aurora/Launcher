package de.brickforceaurora.launcher.installer;

import me.lauriichan.snowframe.extension.Order;

final class InstallStep {

    private final int order;
    private final IInstallStep step;

    public InstallStep(IInstallStep step) {
        this.step = step;
        Order order = step.getClass().getAnnotation(Order.class);
        this.order = order == null ? 0 : order.value();
    }
    
    public final int order() {
        return order;
    }
    
    public final IInstallStep step() {
        return step;
    }

}

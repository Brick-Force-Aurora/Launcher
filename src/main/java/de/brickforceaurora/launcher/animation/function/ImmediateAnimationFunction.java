package de.brickforceaurora.launcher.animation.function;

public final class ImmediateAnimationFunction implements IAnimationFunction {
    
    public static final ImmediateAnimationFunction INSTANCE = new ImmediateAnimationFunction();
    
    private ImmediateAnimationFunction() {
        if (INSTANCE != null) {
            throw new UnsupportedOperationException("Singleton");
        }
    }

    @Override
    public double animate(final boolean regressing, final double elapsed) {
        return regressing ? 0d : 1d;
    }

}

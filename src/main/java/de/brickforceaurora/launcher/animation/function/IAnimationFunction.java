package de.brickforceaurora.launcher.animation.function;

import java.util.concurrent.TimeUnit;

public interface IAnimationFunction {

    static ImmediateAnimationFunction immediate() {
        return ImmediateAnimationFunction.INSTANCE;
    }

    static StepAnimationFunction blink(long duration, TimeUnit unit) {
        return new StepAnimationFunction().newStep().in(true).out(true).duration(duration, unit).progress(0d).add();
    }

    static StepAnimationFunction step() {
        return new StepAnimationFunction();
    }

    static EaseAnimationFunction ease() {
        return new EaseAnimationFunction();
    }

    static FadeAnimationFunction fade() {
        return new FadeAnimationFunction();
    }

    double animate(boolean regressing, double elapsed);

}

package de.brickforceaurora.launcher.animation.function;

import java.util.concurrent.TimeUnit;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

public class StepAnimationFunction implements IAnimationFunction {

    public static enum StepType {
        
        NONE(1, 2),
        IN(0, 3),
        OUT(3, 0),
        BOTH(2, 1);
        
        private static final StepType[] types = StepType.values();
        private final int inToggle, outToggle;
        
        private StepType(int inToggle, int outToggle) {
            this.inToggle = inToggle;
            this.outToggle = outToggle;
        }
        
        public boolean isIn() {
            return this == IN || this == BOTH;
        }
        
        public boolean isOut() {
            return this == OUT || this == BOTH;
        }
        
        public StepType toggleIn() {
            return types[inToggle];
        }
        
        public StepType toggleOut() {
            return types[outToggle];
        }
        
        public StepType setIn(boolean in) {
            if (isIn() == in) {
                return this;
            }
            return toggleIn();
        }
        
        public StepType setOut(boolean out) {
            if (isOut() == out) {
                return this;
            }
            return toggleOut();
        }
        
    }
    
    public static class StepBuilder {

        private final StepAnimationFunction function;
        private double duration = -1d, progress = 0d;
        private StepType type = StepType.NONE;
        
        public StepBuilder(StepAnimationFunction function) {
            this.function = function;
        }
        
        public StepBuilder in(boolean in) {
            this.type = type.setIn(in);
            return this;
        }
        
        public StepBuilder out(boolean out) {
            this.type = type.setOut(out);
            return this;
        }

        public StepBuilder duration(long duration, TimeUnit unit) {
            this.duration = duration / (double) unit.convert(1, TimeUnit.SECONDS);
            return this;
        }

        public StepBuilder duration(double duration) {
            this.duration = duration;
            return this;
        }

        public StepBuilder progress(double progress) {
            this.progress = Math.clamp(progress, 0f, 1f);
            return this;
        }
        
        public StepAnimationFunction add() {
            if (type == StepType.NONE) {
                throw new IllegalArgumentException("In and out can not both be disabled");
            }
            if (duration <= 0) {
                throw new IllegalArgumentException("Duration has to be set");
            }
            function.steps.add(new Step(type, duration, progress));
            return function;
        }
        
    }

    public static record Step(StepType type, double duration, double progress) {}

    private final ObjectArrayList<Step> steps = new ObjectArrayList<>();
    
    public StepBuilder newStep() {
        return new StepBuilder(this);
    }

    @Override
    public double animate(boolean regressing, double elapsed) {
        if (steps.isEmpty()) {
            return regressing ? 0d : 1d;
        }
        Step step;
        double sum = 0d;
        if (regressing) {
            for (int i = steps.size() - 1; i >= 0; i--) {
                step = steps.get(i);
                if (!step.type().isOut()) {
                    continue;
                }
                sum += step.duration();
                if (elapsed < sum) {
                    return step.type().isIn() ? 1d - step.progress() : step.progress();
                }
            }
            return 0d;
        }
        for (int i = 0; i < steps.size(); i++) {
            step = steps.get(i);
            if (!step.type().isIn()) {
                continue;
            }
            sum += step.duration();
            if (elapsed < sum) {
                return step.progress();
            }
        }
        return 1d;
    }

}

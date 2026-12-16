package com.hbm.port.world.world2.wiaj;

import com.hbm.port.world.world2.wiaj.WiajActions.IJarAction;
import java.util.ArrayList;
import java.util.List;

/** Headless port of {@code com.hbm.wiaj.JarScene}. */
public final class JarScene {
    public final List<IJarAction> actions = new ArrayList<>();
    public final JarScript script;

    public int actionNumber = 0;
    public IJarAction currentAction;
    public int currentActionStart = 0;

    public JarScene(JarScript script) {
        this.script = script;
    }

    public JarScene add(IJarAction action) {
        if (this.currentAction == null) this.currentAction = action;
        this.actions.add(action);
        return this;
    }

    /** The once-per-50ms tick routine, identical to the original recursion. */
    public void tick() {
        if (this.currentAction == null) return;

        this.currentAction.act(script.world, this);

        int duration = this.currentAction.getDuration();
        if (this.currentActionStart + duration <= script.ticksElapsed) {
            this.actionNumber++;
            this.currentActionStart = script.ticksElapsed;
            if (actionNumber < this.actions.size()) {
                this.currentAction = this.actions.get(actionNumber);
                tick();
            } else {
                this.currentAction = null;
            }
        }
    }

    public void reset() {
        this.currentAction = this.actions.isEmpty() ? null : this.actions.get(0);
        this.actionNumber = 0;
        this.currentActionStart = script.ticksElapsed;
    }

    public int totalDuration() {
        int total = 0;
        for (IJarAction action : this.actions) total += action.getDuration();
        return total;
    }
}

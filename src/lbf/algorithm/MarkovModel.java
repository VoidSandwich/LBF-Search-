package lbf.algorithm;

import lbf.model.Action;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Online first-order Markov model P(s' | s, a), with empirical rewards and
 * tabular Bellman backups. It learns only from actual transitions observed
 * while the Markov strategy is selected.
 */
public final class MarkovModel {
    private static final double ALPHA = 0.18;
    private static final double GAMMA = 0.90;
    private static final double PLAN_ALPHA = 0.12;

    private final Map<StateAction, TransitionStats> transitionModel = new HashMap<>();
    private final Map<String, EnumMap<Action, Double>> qValues = new HashMap<>();
    private final Map<String, Integer> stateVisits = new HashMap<>();
    private long experienceCount;

    public void registerVisit(String state) {
        stateVisits.merge(state, 1, Integer::sum);
    }

    public double getQ(String state, Action action) {
        EnumMap<Action, Double> values = qValues.get(state);
        return values == null ? 0.0 : values.getOrDefault(action, 0.0);
    }

    public int getVisits(String state, Action action) {
        TransitionStats stats = transitionModel.get(new StateAction(state, action));
        return stats == null ? 0 : stats.visits;
    }

    public double explorationBonus(String state, Action action) {
        int visits = getVisits(state, action);
        int total = Math.max(1, stateVisits.getOrDefault(state, 1));
        return 0.85 * Math.sqrt(Math.log(total + 1.0) / (visits + 1.0));
    }

    public void observe(String state, Action action, double reward, String nextState, Random random) {
        if (state == null || nextState == null || action == null) return;

        StateAction key = new StateAction(state, action);
        TransitionStats stats = transitionModel.computeIfAbsent(key, ignored -> new TransitionStats());
        stats.visits++;
        stats.rewardSum += reward;
        stats.nextStateCounts.merge(nextState, 1, Integer::sum);
        experienceCount++;

        // Direct temporal-difference update from the real transition.
        double old = getQ(state, action);
        double target = reward + GAMMA * maxQ(nextState);
        setQ(state, action, old + ALPHA * (target - old));

        // Dyna-style planning: replay a few learned state/action transitions
        // through the empirical Markov model after every real observation.
        if (!transitionModel.isEmpty()) {
            List<Map.Entry<StateAction, TransitionStats>> entries = new ArrayList<>(transitionModel.entrySet());
            int planningSteps = Math.min(5, entries.size());
            for (int i = 0; i < planningSteps; i++) {
                Map.Entry<StateAction, TransitionStats> sampled = entries.get(random.nextInt(entries.size()));
                StateAction sampledKey = sampled.getKey();
                TransitionStats sampledStats = sampled.getValue();
                double expectedNext = 0.0;
                for (Map.Entry<String, Integer> next : sampledStats.nextStateCounts.entrySet()) {
                    double probability = next.getValue() / (double) sampledStats.visits;
                    expectedNext += probability * maxQ(next.getKey());
                }
                double modelTarget = sampledStats.rewardSum / sampledStats.visits + GAMMA * expectedNext;
                double oldValue = getQ(sampledKey.state, sampledKey.action);
                setQ(sampledKey.state, sampledKey.action,
                        oldValue + PLAN_ALPHA * (modelTarget - oldValue));
            }
        }
    }

    private double maxQ(String state) {
        EnumMap<Action, Double> values = qValues.get(state);
        if (values == null || values.isEmpty()) return 0.0;
        double max = 0.0;
        for (double value : values.values()) max = Math.max(max, value);
        return max;
    }

    private void setQ(String state, Action action, double value) {
        qValues.computeIfAbsent(state, ignored -> new EnumMap<>(Action.class)).put(action, value);
    }

    public long getExperienceCount() { return experienceCount; }
    public int getKnownStateCount() { return stateVisits.size(); }
    public int getKnownTransitionCount() { return transitionModel.size(); }

    public void reset() {
        transitionModel.clear();
        qValues.clear();
        stateVisits.clear();
        experienceCount = 0;
    }

    private static final class StateAction {
        private final String state;
        private final Action action;

        private StateAction(String state, Action action) {
            this.state = state;
            this.action = action;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof StateAction that)) return false;
            return state.equals(that.state) && action == that.action;
        }

        @Override
        public int hashCode() {
            return 31 * state.hashCode() + action.hashCode();
        }
    }

    private static final class TransitionStats {
        private int visits;
        private double rewardSum;
        private final Map<String, Integer> nextStateCounts = new HashMap<>();
    }
}

package lbf.algorithm;

import lbf.model.Action;
import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Grid approximation of Levy-flight search: short moves are common, long runs are rarer. */
public final class LevyFlightStrategy implements SearchStrategy {
    @Override
    public String getName() { return "Полёты Леви"; }

    @Override
    public Action chooseAction(Agent agent, World world, MarkovModel model, Random random) {
        Item target = world.getItemById(agent.getTargetItemId());
        if (target != null && world.distanceTo(agent, target) <= 1) {
            return Action.COLLECT;
        }

        // A visible or signalled target attracts the agent, but random long flights
        // are retained so the strategy still explores unexplored regions.
        if (target != null && random.nextDouble() < 0.78) {
            Action toward = actionToward(agent, target, world, random);
            if (toward != null) return toward;
        }

        if (agent.getLevyStepsRemaining() <= 0 || !isValid(agent, agent.getLevyDirection(), world)) {
            Action direction = chooseValidDirection(agent, world, random);
            agent.setLevyDirection(direction);
            agent.setLevyStepsRemaining(sampleFlightLength(world, random));
        }

        Action chosen = agent.getLevyDirection();
        agent.consumeLevyStep();
        if (isValid(agent, chosen, world)) return chosen;
        return chooseValidDirection(agent, world, random);
    }

    private Action actionToward(Agent agent, Item target, World world, Random random) {
        List<Action> candidates = new ArrayList<>();
        if (target.getX() < agent.getX()) candidates.add(Action.LEFT);
        if (target.getX() > agent.getX()) candidates.add(Action.RIGHT);
        if (target.getY() < agent.getY()) candidates.add(Action.UP);
        if (target.getY() > agent.getY()) candidates.add(Action.DOWN);
        candidates.removeIf(action -> !isValid(agent, action, world));
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }

    private Action chooseValidDirection(Agent agent, World world, Random random) {
        List<Action> valid = new ArrayList<>();
        for (Action action : Action.movementActions()) {
            if (isValid(agent, action, world)) valid.add(action);
        }
        if (valid.isEmpty()) return Action.NOOP;
        return valid.get(random.nextInt(valid.size()));
    }

    private boolean isValid(Agent agent, Action action, World world) {
        if (action == null || !action.isMovement()) return false;
        int x = agent.getX() + action.dx();
        int y = agent.getY() + action.dy();
        return world.isInside(x, y) && !world.isOccupiedByOther(x, y, agent.getId())
                && !world.isItemAt(x, y);
    }

    private int sampleFlightLength(World world, Random random) {
        int max = Math.max(2, world.getConfig().getWidth() + world.getConfig().getHeight());
        double total = 0.0;
        for (int k = 1; k <= max; k++) total += 1.0 / Math.pow(k, 1.5);
        double sample = random.nextDouble() * total;
        for (int k = 1; k <= max; k++) {
            sample -= 1.0 / Math.pow(k, 1.5);
            if (sample <= 0) return k;
        }
        return max;
    }
}

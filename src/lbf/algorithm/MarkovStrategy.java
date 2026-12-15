package lbf.algorithm;

import lbf.model.Action;
import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Uses a learned transition model and exploration bonuses to select actions. */
public final class MarkovStrategy implements SearchStrategy {
    private static final Action[] NON_COLLECT_ACTIONS = {
            Action.UP, Action.DOWN, Action.LEFT, Action.RIGHT, Action.NOOP
    };

    @Override
    public String getName() { return "Модель Маркова"; }

    @Override
    public Action chooseAction(Agent agent, World world, MarkovModel model, Random random) {
        Item target = world.getItemById(agent.getTargetItemId());
        if (target != null && world.distanceTo(agent, target) <= 1) {
            return Action.COLLECT;
        }

        String state = StateEncoder.encode(agent, world);
        model.registerVisit(state);

        List<Action> candidates = new ArrayList<>();
        for (Action action : NON_COLLECT_ACTIONS) {
            if (action == Action.NOOP || isValid(agent, action, world)) candidates.add(action);
        }

        Action bestAction = Action.NOOP;
        double bestScore = -Double.MAX_VALUE;
        int oldDistance = target == null ? Integer.MAX_VALUE
                : world.distanceTo(agent, target);

        for (Action action : candidates) {
            double score = model.getQ(state, action) + model.explorationBonus(state, action);

            // A small navigation prior helps the untrained model find sparse rewards.
            // It is not added to the environment reward and therefore does not make
            // the LBF reward function dense.
            if (target != null && action.isMovement()) {
                int nx = agent.getX() + action.dx();
                int ny = agent.getY() + action.dy();
                int newDistance = World.manhattan(nx, ny, target.getX(), target.getY());
                if (newDistance < oldDistance) score += 0.22;
                else if (newDistance > oldDistance) score -= 0.04;
            }
            score += random.nextDouble() * 0.002;
            if (score > bestScore) {
                bestScore = score;
                bestAction = action;
            }
        }
        return bestAction;
    }

    private boolean isValid(Agent agent, Action action, World world) {
        int x = agent.getX() + action.dx();
        int y = agent.getY() + action.dy();
        return world.isInside(x, y) && !world.isOccupiedByOther(x, y, agent.getId())
                && !world.isItemAt(x, y);
    }
}

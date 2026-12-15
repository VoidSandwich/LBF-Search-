package lbf.algorithm;

import lbf.model.Action;
import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;

import java.util.Random;

public final class RandomSearchStrategy implements SearchStrategy {
    private static final Action[] OPTIONS = {
            Action.UP, Action.DOWN, Action.LEFT, Action.RIGHT, Action.NOOP
    };

    @Override
    public String getName() { return "Случайный поиск"; }

    @Override
    public Action chooseAction(Agent agent, World world, MarkovModel model, Random random) {
        Item target = world.getItemById(agent.getTargetItemId());
        if (target != null && world.distanceTo(agent, target) <= 1) {
            return Action.COLLECT;
        }
        return OPTIONS[random.nextInt(OPTIONS.length)];
    }
}

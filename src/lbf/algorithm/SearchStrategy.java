package lbf.algorithm;

import lbf.model.Action;
import lbf.model.Agent;
import lbf.model.World;

import java.util.Random;

public interface SearchStrategy {
    String getName();
    Action chooseAction(Agent agent, World world, MarkovModel model, Random random);
}

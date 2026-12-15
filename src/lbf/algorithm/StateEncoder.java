package lbf.algorithm;

import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;

/** Builds a compact state from what an agent currently knows (visible or signalled target). */
public final class StateEncoder {
    private StateEncoder() { }

    public static String encode(Agent agent, World world) {
        Item target = world.getItemById(agent.getTargetItemId());
        String direction = "none";
        String distance = "far";
        String itemNeed = "unknown";
        if (target != null) {
            int dx = Integer.compare(target.getX(), agent.getX());
            int dy = Integer.compare(target.getY(), agent.getY());
            direction = dx + "," + dy;
            int d = world.distanceTo(agent, target);
            distance = d <= 1 ? "adjacent" : d <= 3 ? "near" : d <= 6 ? "middle" : "far";
            itemNeed = target.getLevel() <= agent.getLevel() ? "solo-capable" : "needs-team";
        }

        int nearbyAgents = 0;
        for (Agent other : world.getAgents()) {
            if (other.getId() != agent.getId()
                    && World.manhattan(agent.getX(), agent.getY(), other.getX(), other.getY())
                    <= world.getConfig().getVisibilityRadius()) {
                nearbyAgents++;
            }
        }
        String allies = nearbyAgents == 0 ? "0" : nearbyAgents == 1 ? "1" : "2+";
        return "target=" + direction + ";distance=" + distance
                + ";need=" + itemNeed + ";skill=" + agent.getLevel() + ";allies=" + allies;
    }
}

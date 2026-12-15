package lbf.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class World {
    private final WorldConfig config;
    private final List<Agent> agents;
    private final List<Item> items;
    private final int totalInitialItemLevel;
    private final int totalAgentLevel;

    private World(WorldConfig config, List<Agent> agents, List<Item> items,
                  int totalInitialItemLevel, int totalAgentLevel) {
        this.config = config;
        this.agents = agents;
        this.items = items;
        this.totalInitialItemLevel = totalInitialItemLevel;
        this.totalAgentLevel = totalAgentLevel;
    }

    public static World random(WorldConfig config, Random random) {
        List<int[]> cells = new ArrayList<>();
        for (int y = 0; y < config.getHeight(); y++) {
            for (int x = 0; x < config.getWidth(); x++) {
                cells.add(new int[]{x, y});
            }
        }
        Collections.shuffle(cells, random);

        List<Agent> agents = new ArrayList<>();
        int totalAgentLevel = 0;
        for (int i = 0; i < config.getAgentCount(); i++) {
            int[] cell = cells.remove(cells.size() - 1);
            int level = config.getMinAgentLevel()
                    + random.nextInt(config.getMaxAgentLevel() - config.getMinAgentLevel() + 1);
            agents.add(new Agent(i + 1, cell[0], cell[1], level));
            totalAgentLevel += level;
        }

        List<Item> items = new ArrayList<>();
        int totalItemLevel = 0;
        for (int i = 0; i < config.getItemCount(); i++) {
            int[] cell = cells.remove(cells.size() - 1);
            // In forced-cooperation tasks, every item requires the combined skill of all agents.
            int level = config.isForcedCooperation()
                    ? totalAgentLevel
                    : 1 + random.nextInt(Math.max(1, totalAgentLevel));
            items.add(new Item(i + 1, cell[0], cell[1], level));
            totalItemLevel += level;
        }

        return new World(config, agents, items, totalItemLevel, totalAgentLevel);
    }

    public WorldConfig getConfig() { return config; }
    public List<Agent> getAgents() { return Collections.unmodifiableList(agents); }
    public List<Item> getItems() { return Collections.unmodifiableList(items); }
    public int getTotalInitialItemLevel() { return totalInitialItemLevel; }
    public int getTotalAgentLevel() { return totalAgentLevel; }
    public int getRemainingItems() { return items.size(); }
    public boolean isFinished() { return items.isEmpty(); }

    public Item getItemById(int id) {
        for (Item item : items) {
            if (item.getId() == id) return item;
        }
        return null;
    }

    public Item nearestVisibleItem(Agent agent) {
        Item nearest = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Item item : items) {
            int distance = manhattan(agent.getX(), agent.getY(), item.getX(), item.getY());
            if (distance <= config.getVisibilityRadius() && distance < bestDistance) {
                nearest = item;
                bestDistance = distance;
            }
        }
        return nearest;
    }

    public int distanceTo(Agent agent, Item item) {
        return manhattan(agent.getX(), agent.getY(), item.getX(), item.getY());
    }

    public static int manhattan(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < config.getWidth() && y >= 0 && y < config.getHeight();
    }

    public boolean isOccupiedByOther(int x, int y, int agentId) {
        for (Agent other : agents) {
            if (other.getId() != agentId && other.getX() == x && other.getY() == y) {
                return true;
            }
        }
        return false;
    }

    public boolean isItemAt(int x, int y) {
        for (Item item : items) {
            if (item.getX() == x && item.getY() == y) return true;
        }
        return false;
    }

    public void moveAgents(List<Action> actions) {
        // All actions are selected from the same pre-move snapshot. Resolve only
        // destination conflicts (lowest agent id wins) and then apply accepted
        // positions together, so iteration order cannot create chain movements.
        Set<String> occupiedAtStart = new HashSet<>();
        for (Agent agent : agents) {
            occupiedAtStart.add(cellKey(agent.getX(), agent.getY()));
        }

        Map<String, Integer> destinationWinners = new HashMap<>();
        int[][] proposed = new int[agents.size()][2];
        for (int i = 0; i < agents.size(); i++) {
            Agent agent = agents.get(i);
            Action action = i < actions.size() ? actions.get(i) : Action.NOOP;
            agent.setLastAction(action);
            proposed[i][0] = agent.getX();
            proposed[i][1] = agent.getY();
            if (action == null || !action.isMovement()) continue;

            int nx = agent.getX() + action.dx();
            int ny = agent.getY() + action.dy();
            String key = cellKey(nx, ny);
            if (isInside(nx, ny) && !occupiedAtStart.contains(key) && !isItemAt(nx, ny)) {
                proposed[i][0] = nx;
                proposed[i][1] = ny;
                destinationWinners.putIfAbsent(key, i);
            }
        }

        for (int i = 0; i < agents.size(); i++) {
            Agent agent = agents.get(i);
            int nx = proposed[i][0];
            int ny = proposed[i][1];
            String key = cellKey(nx, ny);
            if ((nx != agent.getX() || ny != agent.getY())
                    && destinationWinners.getOrDefault(key, -1) == i) {
                agent.setPosition(nx, ny);
            }
        }
    }

    private String cellKey(int x, int y) {
        return x + ":" + y;
    }

    public void removeItem(Item item) {
        items.remove(item);
    }
}

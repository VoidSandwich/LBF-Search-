package lbf.model;

public final class Agent {
    private final int id;
    private final int level;
    private int x;
    private int y;
    private int targetItemId = -1;
    private Action lastAction = Action.NOOP;
    private double totalReward;
    private double lastReward;
    private Action levyDirection = Action.RIGHT;
    private int levyStepsRemaining;

    public Agent(int id, int x, int y, int level) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.level = Math.max(1, level);
    }

    public int getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getLevel() { return level; }
    public int getTargetItemId() { return targetItemId; }
    public Action getLastAction() { return lastAction; }
    public double getTotalReward() { return totalReward; }
    public double getLastReward() { return lastReward; }
    public Action getLevyDirection() { return levyDirection; }
    public int getLevyStepsRemaining() { return levyStepsRemaining; }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setTargetItemId(int targetItemId) {
        this.targetItemId = targetItemId;
    }

    public void setLastAction(Action lastAction) {
        this.lastAction = lastAction == null ? Action.NOOP : lastAction;
    }

    public void setLastReward(double reward) {
        this.lastReward = reward;
        this.totalReward += reward;
    }

    public void clearLastReward() {
        this.lastReward = 0.0;
    }

    public void setLevyDirection(Action direction) {
        if (direction != null && direction.isMovement()) {
            this.levyDirection = direction;
        }
    }

    public void setLevyStepsRemaining(int steps) {
        this.levyStepsRemaining = Math.max(0, steps);
    }

    public void consumeLevyStep() {
        if (levyStepsRemaining > 0) {
            levyStepsRemaining--;
        }
    }
}

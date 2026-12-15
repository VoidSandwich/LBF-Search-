package lbf.model;

/** Immutable parameters of one LBF episode. */
public final class WorldConfig {
    private final int width;
    private final int height;
    private final int agentCount;
    private final int itemCount;
    private final int minAgentLevel;
    private final int maxAgentLevel;
    private final int visibilityRadius;
    private final int signalRadius;
    private final boolean forcedCooperation;

    public WorldConfig(int width, int height, int agentCount, int itemCount,
                       int minAgentLevel, int maxAgentLevel,
                       int visibilityRadius, int signalRadius,
                       boolean forcedCooperation) {
        this.width = clamp(width, 3, 10);
        this.height = clamp(height, 3, 10);
        int cells = this.width * this.height;
        this.agentCount = clamp(agentCount, 1, Math.max(1, Math.min(12, cells - 1)));
        this.itemCount = clamp(itemCount, 1, Math.max(1, cells - this.agentCount));
        this.minAgentLevel = clamp(Math.min(minAgentLevel, maxAgentLevel), 1, 10);
        this.maxAgentLevel = clamp(Math.max(minAgentLevel, maxAgentLevel), this.minAgentLevel, 10);
        this.visibilityRadius = clamp(visibilityRadius, 1, 10);
        this.signalRadius = clamp(signalRadius, 0, 10);
        this.forcedCooperation = forcedCooperation;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public int getAgentCount() { return agentCount; }
    public int getItemCount() { return itemCount; }
    public int getMinAgentLevel() { return minAgentLevel; }
    public int getMaxAgentLevel() { return maxAgentLevel; }
    public int getVisibilityRadius() { return visibilityRadius; }
    public int getSignalRadius() { return signalRadius; }
    public boolean isForcedCooperation() { return forcedCooperation; }
}

package lbf.model;

public final class Item {
    private final int id;
    private final int x;
    private final int y;
    private final int level;

    public Item(int id, int x, int y, int level) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.level = Math.max(1, level);
    }

    public int getId() { return id; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getLevel() { return level; }
}

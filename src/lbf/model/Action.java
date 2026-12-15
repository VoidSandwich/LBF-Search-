package lbf.model;

/** Discrete action space used by the LBF environment. */
public enum Action {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0),
    COLLECT(0, 0),
    NOOP(0, 0);

    private final int dx;
    private final int dy;

    Action(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    public boolean isMovement() {
        return this == UP || this == DOWN || this == LEFT || this == RIGHT;
    }

    public static Action[] movementActions() {
        return new Action[]{UP, DOWN, LEFT, RIGHT};
    }
}

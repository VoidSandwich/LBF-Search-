package lbf.ui;

import lbf.model.Agent;
import lbf.model.Item;
import lbf.model.World;
import lbf.engine.SimulationEngine;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;

/** White, pixel-art board renderer. */
@SuppressWarnings("serial")
public final class SimulationPanel extends JPanel {
    private static final Color GRID = new Color(224, 229, 234);
    private static final Color TEXT = new Color(55, 65, 75);
    private static final Color BOLT_OUTLINE = new Color(20, 31, 35);
    private static final Color BOLT_HEAD = new Color(43, 91, 91);
    private static final Color BOLT_SHAFT = new Color(151, 218, 235);
    private static final Color BOLT_HIGHLIGHT = new Color(220, 247, 252);
    private static final Color ROBOT_OUTLINE = new Color(18, 24, 27);
    private static final Color ROBOT_BODY = new Color(239, 230, 207);
    private static final Color ROBOT_LIGHT = new Color(255, 249, 232);
    private static final Color ROBOT_MINT = new Color(105, 220, 194);
    private static final Color[] AGENT_COLORS = {
            new Color(53, 121, 190), new Color(36, 151, 129), new Color(153, 98, 183),
            new Color(224, 117, 75), new Color(82, 133, 87), new Color(192, 91, 128),
            new Color(89, 113, 166), new Color(173, 131, 56), new Color(66, 145, 159),
            new Color(135, 117, 99), new Color(130, 113, 179), new Color(97, 139, 90)
    };

    private final SimulationEngine engine;

    public SimulationPanel(SimulationEngine engine) {
        this.engine = engine;
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(690, 650));
        setMinimumSize(new Dimension(460, 420));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            World world = engine.getWorld();
            if (world == null) return;

            int panelW = getWidth();
            int panelH = getHeight();
            int availableW = panelW - 84;
            int availableH = panelH - 72;
            int cell = Math.max(22, Math.min(58,
                    Math.min(availableW / world.getConfig().getWidth(),
                            availableH / world.getConfig().getHeight())));
            int boardW = cell * world.getConfig().getWidth();
            int boardH = cell * world.getConfig().getHeight();
            int left = (panelW - boardW) / 2;
            int top = Math.max(20, (panelH - boardH - 24) / 2 - 8);

            drawVision(g, world, left, top, cell);
            drawGrid(g, world, left, top, cell);
            drawItems(g, world, left, top, cell);
            drawAgents(g, world, left, top, cell);
            drawLegend(g, left, top + boardH + 22, boardW);
        } finally {
            g.dispose();
        }
    }

    private void drawVision(Graphics2D g, World world, int left, int top, int cell) {
        Color wash = new Color(65, 145, 210, 17);
        int radius = world.getConfig().getVisibilityRadius();
        for (Agent agent : world.getAgents()) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (Math.abs(dx) + Math.abs(dy) > radius) continue;
                    int x = agent.getX() + dx;
                    int y = agent.getY() + dy;
                    if (!world.isInside(x, y)) continue;
                    g.setColor(wash);
                    g.fillRect(left + x * cell + 1, top + y * cell + 1, cell - 1, cell - 1);
                }
            }
        }
    }

    private void drawGrid(Graphics2D g, World world, int left, int top, int cell) {
        int width = world.getConfig().getWidth();
        int height = world.getConfig().getHeight();
        g.setColor(GRID);
        g.setStroke(new BasicStroke(1f));
        for (int x = 0; x <= width; x++) {
            int px = left + x * cell;
            g.drawLine(px, top, px, top + height * cell);
        }
        for (int y = 0; y <= height; y++) {
            int py = top + y * cell;
            g.drawLine(left, py, left + width * cell, py);
        }
        g.setColor(new Color(187, 195, 203));
        g.drawRect(left, top, width * cell, height * cell);
    }

    private void drawItems(Graphics2D g, World world, int left, int top, int cell) {
        for (Item item : world.getItems()) {
            int x = left + item.getX() * cell;
            int y = top + item.getY() * cell;
            drawPixelBolt(g, x, y, cell);
            drawLevelTag(g, x, y, cell, item.getLevel(), new Color(255, 255, 255), new Color(24, 42, 48));
        }
    }

    /** Diagonal pixel-art bolt: dark teal head, pale-blue threaded shaft and heavy outline. */
    private void drawPixelBolt(Graphics2D g, int x, int y, int cell) {
        int cx = x + cell / 2;
        int cy = y + cell / 2;
        int unit = Math.max(2, cell / 14);
        Graphics2D bolt = (Graphics2D) g.create();
        bolt.rotate(-Math.PI / 4.0, cx, cy); // lower-left to upper-right
        bolt.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        int shaftW = 4 * unit;
        int shaftH = 10 * unit;
        int sx = cx - shaftW / 2;
        int sy = cy - 5 * unit;
        bolt.setColor(BOLT_OUTLINE);
        bolt.fillRect(sx - unit, sy - unit, shaftW + 2 * unit, shaftH + 2 * unit);
        bolt.setColor(BOLT_SHAFT);
        bolt.fillRect(sx, sy, shaftW, shaftH);
        bolt.setColor(BOLT_HIGHLIGHT);
        bolt.fillRect(sx + unit / 2, sy + unit, Math.max(1, unit), shaftH - 2 * unit);

        // Five clearly visible thread ridges across the shaft.
        bolt.setColor(BOLT_OUTLINE);
        for (int i = 0; i < 5; i++) {
            int ty = sy + unit + i * 2 * unit;
            bolt.fillRect(sx - unit, ty, shaftW + 2 * unit, unit);
        }
        bolt.setColor(BOLT_SHAFT);
        for (int i = 0; i < 5; i++) {
            int ty = sy + unit + i * 2 * unit;
            bolt.fillRect(sx, ty + Math.max(1, unit / 3), shaftW, Math.max(1, unit / 2));
        }
        bolt.setColor(BOLT_HIGHLIGHT);
        bolt.fillRect(sx + unit, sy + unit, unit / 2 + 1, shaftH - 2 * unit);

        // Flatter hexagonal bolt head (wider and lower than the previous cap).
        int headWidth = 10 * unit;
        int headHeight = 4 * unit;
        int hx = cx - headWidth / 2;
        int hy = cy - 8 * unit;
        bolt.setColor(BOLT_OUTLINE);
        bolt.fillRect(hx + unit, hy, headWidth - 2 * unit, headHeight);
        bolt.fillRect(hx, hy + unit, headWidth, headHeight - 2 * unit);
        bolt.setColor(BOLT_HEAD);
        bolt.fillRect(hx + unit, hy + unit, headWidth - 2 * unit, headHeight - 2 * unit);
        bolt.setColor(new Color(102, 157, 151));
        bolt.fillRect(hx + 2 * unit, hy + unit, 3 * unit, unit);
        bolt.setColor(BOLT_HIGHLIGHT);
        bolt.fillRect(hx + 2 * unit, hy + unit, unit, unit);
        bolt.dispose();
    }

    private void drawAgents(Graphics2D g, World world, int left, int top, int cell) {
        for (Agent agent : world.getAgents()) {
            int x = left + agent.getX() * cell;
            int y = top + agent.getY() * cell;
            drawPixelRobot(g, x, y, cell, agentColor(agent.getId()));
            drawLevelTag(g, x, y, cell, agent.getLevel(), Color.WHITE, new Color(40, 54, 68));

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, cell / 5)));
            g.setColor(new Color(35, 45, 55));
            g.drawString("A" + agent.getId(), x + 3, y + Math.max(10, cell / 4));
        }
    }

    /** Uniform cream-and-mint pixel robot; identity is shown separately as A1, A2, ... */
    private void drawPixelRobot(Graphics2D g, int x, int y, int cell, Color ignoredAccent) {
        int u = Math.max(2, cell / 12);
        int cx = x + cell / 2;
        int cy = y + cell / 2;

        // Antenna: dark stem and mint pixel at its tip.
        g.setColor(ROBOT_OUTLINE);
        g.fillRect(cx - u, cy - 5 * u, 2 * u, 3 * u);
        g.fillRect(cx - 2 * u, cy - 6 * u, 4 * u, 2 * u);
        g.setColor(ROBOT_MINT);
        g.fillRect(cx - u, cy - 6 * u, 2 * u, u);

        // Short arms and legs, all with black pixel contours.
        g.setColor(ROBOT_OUTLINE);
        g.fillRect(cx - 5 * u, cy + u, 2 * u, 3 * u);
        g.fillRect(cx + 3 * u, cy + u, 2 * u, 3 * u);
        g.fillRect(cx - 3 * u, cy + 5 * u, 2 * u, 3 * u);
        g.fillRect(cx + u, cy + 5 * u, 2 * u, 3 * u);
        g.setColor(ROBOT_BODY);
        g.fillRect(cx - 4 * u, cy + 2 * u, u, u);
        g.fillRect(cx + 3 * u, cy + 2 * u, u, u);
        g.fillRect(cx - 2 * u, cy + 6 * u, u, u);
        g.fillRect(cx + u, cy + 6 * u, u, u);

        // Rectangular torso with heavy outline and light inset.
        g.setColor(ROBOT_OUTLINE);
        g.fillRect(cx - 4 * u, cy, 8 * u, 6 * u);
        g.setColor(ROBOT_BODY);
        g.fillRect(cx - 3 * u, cy + u, 6 * u, 4 * u);
        g.setColor(ROBOT_LIGHT);
        g.fillRect(cx - 2 * u, cy + u, 4 * u, u);

        // Square head, beige face, mint eyes and horizontal mouth.
        g.setColor(ROBOT_OUTLINE);
        g.fillRect(cx - 5 * u, cy - 4 * u, 10 * u, 6 * u);
        g.fillRect(cx - 4 * u, cy - 5 * u, 8 * u, 8 * u);
        g.setColor(ROBOT_BODY);
        g.fillRect(cx - 4 * u, cy - 4 * u, 8 * u, 6 * u);
        g.setColor(ROBOT_LIGHT);
        g.fillRect(cx - 3 * u, cy - 4 * u, 6 * u, u);
        g.setColor(ROBOT_MINT);
        g.fillRect(cx - 2 * u, cy - 2 * u, u, u);
        g.fillRect(cx + u, cy - 2 * u, u, u);
        g.fillRect(cx - u, cy, 2 * u, Math.max(1, u / 2));
    }

    private void drawLevelTag(Graphics2D g, int x, int y, int cell, int level,
                              Color background, Color foreground) {
        String text = Integer.toString(level);
        int fontSize = Math.max(9, cell / 5);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        FontMetrics fm = g.getFontMetrics();
        int pad = 3;
        int w = fm.stringWidth(text) + pad * 2;
        int h = fm.getHeight() - 1;
        int tx = x + cell - w - 2;
        int ty = y + cell - h - 2;
        g.setColor(new Color(background.getRed(), background.getGreen(), background.getBlue(), 235));
        g.fillRect(tx, ty, w, h);
        g.setColor(foreground);
        g.drawString(text, tx + pad, ty + fm.getAscent() - 1);
    }

    private void drawLegend(Graphics2D g, int left, int y, int boardW) {
        g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        g.setColor(TEXT);
        int x = left;
        g.setColor(BOLT_SHAFT);
        g.fillRect(x, y - 9, 12, 12);
        g.setColor(TEXT);
        g.drawString("предмет", x + 18, y + 1);
        x += 95;

        g.setColor(ROBOT_BODY);
        g.fillRect(x, y - 9, 12, 12);
        g.setColor(TEXT);
        g.drawString("агент", x + 18, y + 1);
        x += 82;

        g.setColor(new Color(65, 145, 210, 80));
        g.fillRect(x, y - 9, 12, 12);
        g.setColor(TEXT);
        g.drawString("область наблюдения", x + 18, y + 1);
    }

    private Color agentColor(int id) {
        return AGENT_COLORS[(id - 1) % AGENT_COLORS.length];
    }
}

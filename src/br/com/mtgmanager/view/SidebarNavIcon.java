package br.com.mtgmanager.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Ícones exclusivos da navegação lateral. Cada item possui um desenho próprio. */
public final class SidebarNavIcon implements Icon {
    public enum Type { HOME, CARD, USERS, DECK, VALIDATION, TOURNAMENT, REPORTS }

    private final Type type;
    private final int size;
    private Color color;

    public SidebarNavIcon(Type type, Color color, int size) {
        this.type = type == null ? Type.HOME : type;
        this.color = color == null ? new Color(143, 157, 180) : color;
        this.size = Math.max(16, size);
    }

    public void setColor(Color color) {
        this.color = color == null ? new Color(143, 157, 180) : color;
    }

    @Override public int getIconWidth() { return size; }
    @Override public int getIconHeight() { return size; }

    @Override
    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.translate(x, y);
            double scale = size / 24.0;
            g.scale(scale, scale);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setColor(color);
            g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case HOME -> drawHome(g);
                case CARD -> drawCard(g);
                case USERS -> drawUsers(g);
                case DECK -> drawDeck(g);
                case VALIDATION -> drawShield(g);
                case TOURNAMENT -> drawTrophy(g);
                case REPORTS -> drawReports(g);
            }
        } finally {
            g.dispose();
        }
    }

    private static void drawHome(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(3, 11); p.lineTo(12, 3.5); p.lineTo(21, 11);
        g.draw(p);
        g.drawRoundRect(6, 10, 13, 11, 2, 2);
        g.drawRoundRect(10, 14, 4, 7, 1, 1);
    }

    private static void drawCard(Graphics2D g) {
        g.drawRoundRect(5, 3, 14, 19, 2, 2);
        g.drawRoundRect(8, 5, 8, 5, 1, 1);
        g.drawLine(8, 13, 16, 13);
        g.drawLine(8, 16, 16, 16);
        g.drawLine(8, 19, 13, 19);
    }

    private static void drawUsers(Graphics2D g) {
        g.drawOval(9, 4, 6, 6);
        g.drawArc(6, 11, 13, 10, 0, 180);
        g.drawOval(3, 7, 5, 5);
        g.drawArc(1, 13, 7, 7, 5, 155);
        g.drawOval(16, 7, 5, 5);
        g.drawArc(16, 13, 7, 7, 20, 155);
    }

    private static void drawDeck(Graphics2D g) {
        g.drawRoundRect(3, 6, 13, 16, 2, 2);
        g.drawRoundRect(7, 3, 13, 16, 2, 2);
        g.drawRoundRect(11, 1, 11, 15, 2, 2);
        g.drawLine(13, 6, 19, 6);
        g.drawLine(13, 9, 19, 9);
        g.drawLine(13, 12, 17, 12);
    }

    private static void drawShield(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(12, 2); p.lineTo(20, 5); p.lineTo(19, 13.5);
        p.curveTo(18.5, 17, 15.5, 20.5, 12, 22);
        p.curveTo(8.5, 20.5, 5.5, 17, 5, 13.5); p.lineTo(4, 5); p.closePath();
        g.draw(p);
        g.drawLine(8, 12, 11, 15);
        g.drawLine(11, 15, 17, 9);
    }

    private static void drawTrophy(Graphics2D g) {
        g.drawRoundRect(7, 3, 10, 11, 2, 2);
        g.drawArc(2, 4, 7, 9, 270, 180);
        g.drawArc(15, 4, 7, 9, 90, 180);
        g.drawLine(12, 14, 12, 18);
        g.drawLine(8, 18, 16, 18);
        g.drawLine(7, 21, 17, 21);
        g.drawLine(9, 18, 8, 21);
        g.drawLine(15, 18, 16, 21);
    }

    private static void drawReports(Graphics2D g) {
        g.drawLine(3, 3, 3, 21);
        g.drawLine(3, 21, 22, 21);
        g.drawRoundRect(6, 13, 4, 8, 1, 1);
        g.drawRoundRect(11, 9, 4, 12, 1, 1);
        g.drawRoundRect(16, 4, 4, 17, 1, 1);
        g.drawLine(8, 10, 13, 7);
        g.drawLine(13, 7, 18, 3);
    }
}

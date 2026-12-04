package br.com.mtgmanager.view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.util.Locale;

import javax.swing.Icon;

/**
 * Ícones vetoriais do MTG Manager.
 * Implementação separada de UI.java para garantir que o Eclipse gere
 * AppIcon.class como unidade de compilação própria e substituir versões antigas.
 * Não utiliza caracteres Unicode, emojis ou fontes externas.
 */
public final class AppIcon implements Icon {
    private final String key;
    private final int size;
    private Color color;

    public AppIcon(String key, Color color, int size) {
        this.key = key == null ? "cards" : key.trim().toLowerCase(Locale.ROOT);
        this.color = color == null ? new Color(143, 157, 180) : color;
        this.size = Math.max(12, size);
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
            g.setStroke(new BasicStroke(1.85f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (key) {
                case "home": case "dashboard": drawHome(g); break;
                case "cards": case "card": drawCards(g); break;
                case "users": case "player": case "players": drawUsers(g); break;
                case "decks": case "deck": drawDecks(g); break;
                case "shield-check": case "validation": drawShield(g); break;
                case "trophy": case "tournaments": case "tournament": drawTrophy(g); break;
                case "chart": case "reports": drawChart(g); break;
                case "crown": case "commander": drawCrown(g); break;
                case "database": drawDatabase(g); break;
                case "check": case "success": drawCheck(g); break;
                case "info": drawInfo(g); break;
                case "warning": drawWarning(g); break;
                case "close": case "error": drawClose(g); break;
                case "help": drawHelp(g); break;
                default: drawCards(g); break;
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

    private static void drawCards(Graphics2D g) {
        g.drawRoundRect(4, 4, 13, 17, 2, 2);
        g.drawRoundRect(8, 2, 13, 17, 2, 2);
        g.drawLine(11, 8, 18, 8);
        g.drawLine(11, 11, 18, 11);
        g.drawLine(11, 14, 16, 14);
    }

    private static void drawUsers(Graphics2D g) {
        g.drawOval(9, 4, 6, 6);
        g.drawArc(6, 11, 13, 10, 0, 180);
        g.drawArc(2, 8, 8, 10, 25, 135);
        g.drawArc(15, 8, 8, 10, 20, 135);
    }

    private static void drawDecks(Graphics2D g) {
        g.drawRoundRect(5, 3, 14, 18, 2, 2);
        g.drawLine(8, 8, 16, 8);
        g.drawLine(8, 12, 16, 12);
        g.drawLine(8, 16, 13, 16);
    }

    private static void drawShield(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(12, 2.5); p.lineTo(20, 5.5); p.lineTo(19, 13.5);
        p.curveTo(18.5, 17, 15.5, 20, 12, 22);
        p.curveTo(8.5, 20, 5.5, 17, 5, 13.5); p.lineTo(4, 5.5); p.closePath();
        g.draw(p);
        g.drawLine(8, 12, 11, 15); g.drawLine(11, 15, 17, 9);
    }

    private static void drawTrophy(Graphics2D g) {
        g.drawRoundRect(7, 3, 10, 12, 2, 2);
        g.drawArc(2, 4, 7, 9, 270, 180);
        g.drawArc(15, 4, 7, 9, 90, 180);
        g.drawLine(12, 15, 12, 19); g.drawLine(8, 20, 16, 20); g.drawLine(7, 22, 17, 22);
    }

    private static void drawChart(Graphics2D g) {
        g.drawLine(4, 3, 4, 21); g.drawLine(4, 21, 21, 21);
        g.drawRoundRect(7, 13, 3, 8, 1, 1);
        g.drawRoundRect(12, 9, 3, 12, 1, 1);
        g.drawRoundRect(17, 4, 3, 17, 1, 1);
    }

    private static void drawCrown(Graphics2D g) {
        Path2D p = new Path2D.Double();
        p.moveTo(3, 7); p.lineTo(7.5, 11); p.lineTo(12, 4); p.lineTo(16.5, 11);
        p.lineTo(21, 7); p.lineTo(19, 19); p.lineTo(5, 19); p.closePath();
        g.draw(p); g.drawLine(6, 22, 18, 22);
        g.fillOval(2, 6, 3, 3); g.fillOval(11, 3, 3, 3); g.fillOval(19, 6, 3, 3);
    }

    private static void drawDatabase(Graphics2D g) {
        g.drawOval(4, 3, 16, 6); g.drawLine(4, 6, 4, 18); g.drawLine(20, 6, 20, 18);
        g.drawArc(4, 9, 16, 6, 0, -180); g.drawArc(4, 15, 16, 6, 0, -180);
    }

    private static void drawCheck(Graphics2D g) {
        g.drawLine(4, 12, 9, 17); g.drawLine(9, 17, 20, 6);
    }

    private static void drawInfo(Graphics2D g) {
        g.drawOval(3, 3, 18, 18); g.drawLine(12, 10, 12, 16); g.fillOval(11, 6, 2, 2);
    }

    private static void drawWarning(Graphics2D g) {
        Path2D p = new Path2D.Double(); p.moveTo(12, 3); p.lineTo(22, 20); p.lineTo(2, 20); p.closePath();
        g.draw(p); g.drawLine(12, 9, 12, 14); g.fillOval(11, 16, 2, 2);
    }

    private static void drawClose(Graphics2D g) {
        g.drawLine(5, 5, 19, 19); g.drawLine(19, 5, 5, 19);
    }

    private static void drawHelp(Graphics2D g) {
        g.drawOval(3, 3, 18, 18); g.drawArc(8, 7, 8, 7, 0, 190); g.drawLine(12, 13, 12, 16); g.fillOval(11, 18, 2, 2);
    }
}

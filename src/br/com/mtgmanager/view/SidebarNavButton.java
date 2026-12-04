package br.com.mtgmanager.view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/** Botão de navegação com ícone vetorial exclusivo e estado visual próprio. */
final class SidebarNavButton extends JButton {
    private static final long serialVersionUID = 1L;
    private boolean selected;
    private boolean hovered;
    private final SidebarNavIcon icon;

    SidebarNavButton(SidebarNavIcon.Type iconType, String label) {
        super(label);
        icon = new SidebarNavIcon(iconType, Theme.MUTED, 19);
        setIcon(icon);
        setFont(Theme.font(13, Font.PLAIN));
        setForeground(Theme.MUTED);
        setHorizontalAlignment(SwingConstants.LEFT);
        setHorizontalTextPosition(SwingConstants.RIGHT);
        setVerticalTextPosition(SwingConstants.CENTER);
        setIconTextGap(13);
        setBorder(new EmptyBorder(12, 17, 12, 12));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(210, 44));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        setMinimumSize(new Dimension(190, 44));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
        });
    }

    void setSelectedState(boolean selected) {
        this.selected = selected;
        setForeground(selected ? Theme.TEXT : Theme.MUTED);
        setFont(Theme.font(13, selected ? Font.BOLD : Font.PLAIN));
        icon.setColor(selected ? Theme.ACCENT_2 : Theme.MUTED);
        repaint();
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g.setColor(new Color(126, 105, 255, 38));
                g.fillRoundRect(5, 1, getWidth() - 10, getHeight() - 2, 12, 12);
                g.setColor(Theme.ACCENT);
                g.fillRoundRect(5, 9, 3, getHeight() - 18, 4, 4);
            } else if (hovered) {
                g.setColor(new Color(255, 255, 255, 9));
                g.fillRoundRect(5, 1, getWidth() - 10, getHeight() - 2, 12, 12);
            }
        } finally {
            g.dispose();
        }
        super.paintComponent(graphics);
    }
}

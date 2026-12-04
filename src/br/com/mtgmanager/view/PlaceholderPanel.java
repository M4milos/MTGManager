package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

class PlaceholderPanel extends JPanel {
    PlaceholderPanel(String title, String subtitle, String symbol, String message) {
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(4, 32, 28, 34));
        setLayout(new BorderLayout());
        JPanel content = new JPanel(new GridLayout(1, 1)); content.setOpaque(false);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 20, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(55, 55, 55, 55));
        RoundedPanel icon = new RoundedPanel(new Color(126,105,255,32), 20);
        icon.setPreferredSize(new Dimension(76,76)); icon.setMaximumSize(new Dimension(76,76)); icon.setLayout(new BorderLayout());
        JLabel glyph = new JLabel(); glyph.setHorizontalAlignment(SwingConstants.CENTER); glyph.setVerticalAlignment(SwingConstants.CENTER);
        glyph.setIcon(new MtgIcon(symbol, Theme.ACCENT_2, 38));
        icon.add(glyph, BorderLayout.CENTER);
        icon.setAlignmentX(CENTER_ALIGNMENT);
        JLabel heading = new JLabel(title); heading.setForeground(Theme.TEXT); heading.setFont(Theme.font(22, Font.BOLD)); heading.setAlignmentX(CENTER_ALIGNMENT);
        JLabel desc = new JLabel(subtitle); desc.setForeground(Theme.MUTED); desc.setFont(Theme.font(12, Font.PLAIN)); desc.setAlignmentX(CENTER_ALIGNMENT);
        RoundedPanel status = new RoundedPanel(new Color(126,105,255,25), 20); status.setLayout(new BorderLayout()); status.setMaximumSize(new Dimension(155, 30)); status.setPreferredSize(new Dimension(155,30));
        JLabel statusText = new JLabel("EM DESENVOLVIMENTO", SwingConstants.CENTER); statusText.setForeground(new Color(185,175,255)); statusText.setFont(Theme.font(8, Font.BOLD)); status.add(statusText); status.setAlignmentX(CENTER_ALIGNMENT);
        JLabel body = new JLabel("<html><div style='text-align:center;width:390px'>" + message + "</div></html>"); body.setForeground(Theme.MUTED); body.setFont(Theme.font(12, Font.PLAIN)); body.setAlignmentX(CENTER_ALIGNMENT);
        card.add(Box.createVerticalGlue()); card.add(icon); card.add(Box.createVerticalStrut(22)); card.add(status); card.add(Box.createVerticalStrut(18)); card.add(heading); card.add(Box.createVerticalStrut(7)); card.add(desc); card.add(Box.createVerticalStrut(18)); card.add(body); card.add(Box.createVerticalGlue());
        content.add(card); add(content, BorderLayout.CENTER);
    }
}

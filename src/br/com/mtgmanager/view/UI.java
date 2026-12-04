package br.com.mtgmanager.view;

import java.awt.BasicStroke;
import javax.swing.WindowConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import javax.swing.JTextArea;
import javax.swing.JLabel;
import javax.swing.JDialog;
import java.awt.Window;
import java.awt.FlowLayout;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;

final class Theme {
    static final Color BG = new Color(13, 17, 27);
    static final Color SIDEBAR = new Color(17, 22, 34);
    static final Color SURFACE = new Color(24, 31, 46);
    static final Color SURFACE_2 = new Color(29, 38, 55);
    static final Color BORDER = new Color(43, 54, 75);
    static final Color TEXT = new Color(235, 240, 250);
    static final Color MUTED = new Color(143, 157, 180);
    static final Color ACCENT = new Color(126, 105, 255);
    static final Color ACCENT_2 = new Color(75, 190, 190);
    static final Color GREEN = new Color(73, 195, 145);
    static final Color RED = new Color(241, 105, 120);

    private Theme() {}

    static Font font(float size, int style) {
        return new Font("Segoe UI", style, Math.round(size));
    }

    private enum DialogType {
        SUCCESS("check", GREEN),
        INFO("info", ACCENT_2),
        WARNING("warning", new Color(235, 177, 75)),
        ERROR("close", RED),
        CONFIRM("help", new Color(235, 177, 75));

        final String iconKey;
        final Color color;

        DialogType(String iconKey, Color color) {
            this.iconKey = iconKey;
            this.color = color;
        }
    }

    static boolean confirm(Component parent, String title, String message, String detail,
            String confirmText, String cancelText) {
        final boolean[] confirmed = { false };
        JDialog dialog = createDialog(parent, title, message, detail, DialogType.CONFIRM);
        JPanel buttons = createDialogButtonPanel();

        ActionButton cancel = new ActionButton(cancelText, SURFACE_2,
                new Color(55, 67, 91), TEXT);
        ActionButton confirm = new ActionButton(confirmText, new Color(123, 48, 66),
                new Color(157, 58, 80), Color.WHITE);

        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        buttons.add(cancel);
        buttons.add(confirm);

        addDialogButtons(dialog, buttons);
        dialog.getRootPane().setDefaultButton(confirm);
        dialog.setVisible(true);
        return confirmed[0];
    }

    static void success(Component parent, String title, String message) {
        showDialog(parent, title, message, null, DialogType.SUCCESS);
    }

    static void info(Component parent, String title, String message) {
        showDialog(parent, title, message, null, DialogType.INFO);
    }

    static void warning(Component parent, String title, String message) {
        showDialog(parent, title, message, null, DialogType.WARNING);
    }

    static void error(Component parent, String title, String message) {
        showDialog(parent, title, message, null, DialogType.ERROR);
    }

    private static void showDialog(Component parent, String title, String message,
            String detail, DialogType type) {
        JDialog dialog = createDialog(parent, title, message, detail, type);
        JPanel buttons = createDialogButtonPanel();
        ActionButton close = new ActionButton("Entendi", ACCENT,
                new Color(145, 128, 255), Color.WHITE);
        close.addActionListener(e -> dialog.dispose());
        buttons.add(close);
        addDialogButtons(dialog, buttons);
        dialog.getRootPane().setDefaultButton(close);
        dialog.setVisible(true);
    }

    private static JDialog createDialog(Component parent, String title, String message,
            String detail, DialogType type) {
        Window owner = parent == null ? null : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(SURFACE);
        root.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                BorderFactory.createEmptyBorder(0, 0, 16, 0)));

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(SIDEBAR);
        header.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 12));
        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(TEXT);
        titleLabel.setFont(font(13, Font.BOLD));
        ActionButton close = new ActionButton("×", SURFACE_2,
                new Color(74, 83, 105), TEXT);
        close.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        close.addActionListener(e -> dialog.dispose());
        header.add(titleLabel, BorderLayout.CENTER);
        header.add(close, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(15, 0));
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(2, 22, 0, 22));

        RoundedPanel icon = new RoundedPanel(
                new Color(type.color.getRed(), type.color.getGreen(), type.color.getBlue(), 34),
                15,
                new Color(type.color.getRed(), type.color.getGreen(), type.color.getBlue(), 95));
        icon.setPreferredSize(new Dimension(48, 48));
        icon.setLayout(new BorderLayout());
        JLabel iconText = new JLabel();
        iconText.setHorizontalAlignment(SwingConstants.CENTER);
        iconText.setVerticalAlignment(SwingConstants.CENTER);
        iconText.setIcon(new MtgIcon(type.iconKey, type.color, 25));
        icon.add(iconText, BorderLayout.CENTER);
        content.add(icon, BorderLayout.WEST);

        JPanel texts = new JPanel(new BorderLayout(0, 8));
        texts.setOpaque(false);
        JTextArea messageText = createDialogText(message, TEXT, 13, Font.BOLD);
        texts.add(messageText, BorderLayout.NORTH);
        if (detail != null && !detail.isBlank()) {
            JTextArea detailText = createDialogText(detail, MUTED, 11, Font.PLAIN);
            texts.add(detailText, BorderLayout.CENTER);
        }
        content.add(texts, BorderLayout.CENTER);
        root.add(content, BorderLayout.CENTER);

        dialog.setContentPane(root);
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setSize(Math.max(470, size.width), Math.max(170, size.height));
        dialog.setLocationRelativeTo(parent);
        return dialog;
    }

    private static JTextArea createDialogText(String text, Color foreground, int size, int style) {
        JTextArea area = new JTextArea(text == null ? "" : text);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setForeground(foreground);
        area.setFont(font(size, style));
        area.setBorder(BorderFactory.createEmptyBorder(1, 0, 1, 0));
        area.setColumns(42);
        return area;
    }

    private static JPanel createDialogButtonPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 18, 0, 18));
        return panel;
    }

    private static void addDialogButtons(JDialog dialog, JPanel buttons) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(buttons, BorderLayout.EAST);
        dialog.getContentPane().add(wrapper, BorderLayout.SOUTH);
        dialog.pack();
        Dimension size = dialog.getSize();
        dialog.setSize(Math.max(470, size.width), Math.max(170, size.height));
        dialog.setLocationRelativeTo(dialog.getOwner());
    }

    /** Padroniza o campo e a lista suspensa para evitar texto branco sobre fundo claro. */
    static <T> void styleCombo(JComboBox<T> combo) {
        combo.setFont(font(12, Font.PLAIN));
        combo.setForeground(TEXT);
        combo.setBackground(SURFACE_2);
        combo.setOpaque(true);
        combo.setMaximumRowCount(12);
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(2, 5, 2, 5)));
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                JLabel label = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                label.setFont(font(12, Font.PLAIN));
                label.setOpaque(true);
                label.setBorder(new EmptyBorder(8, 10, 8, 10));
                label.setForeground(isSelected ? Color.WHITE : TEXT);
                label.setBackground(isSelected ? new Color(72, 65, 135)
                        : (index % 2 == 0 ? SURFACE_2 : SURFACE));
                return label;
            }
        });
        combo.setToolTipText(combo.getToolTipText());
    }

    static void setup() {
        UIManager.put("OptionPane.background", SURFACE);
        UIManager.put("Panel.background", SURFACE);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.foreground", TEXT);
        UIManager.put("OptionPane.buttonFont", font(12, Font.BOLD));
        UIManager.put("Button.background", SURFACE_2);
        UIManager.put("Button.foreground", TEXT);
        UIManager.put("TextField.background", SURFACE_2);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("ComboBox.background", SURFACE_2);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", new Color(72, 65, 135));
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("ComboBox.disabledForeground", MUTED);
        UIManager.put("ComboBox.buttonBackground", SURFACE_2);
        UIManager.put("ComboBox.buttonShadow", BORDER);
        UIManager.put("ComboBox.buttonDarkShadow", BORDER);
        UIManager.put("ComboBox.buttonHighlight", SURFACE_2);
        UIManager.put("List.background", SURFACE);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("List.selectionBackground", new Color(72, 65, 135));
        UIManager.put("List.selectionForeground", Color.WHITE);
    }
}

class RoundedPanel extends JPanel {
    private final Color fill;
    private final Color outline;
    private final int radius;

    RoundedPanel(Color fill, int radius) { this(fill, radius, null); }
    RoundedPanel(Color fill, int radius, Color outline) {
        this.fill = fill;
        this.radius = radius;
        this.outline = outline;
        setOpaque(false);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(fill);
        g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        if (outline != null) {
            g.setColor(outline);
            g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        }
        g.dispose();
        super.paintComponent(graphics);
    }
}

class GradientPanel extends JPanel {
    private final Color start;
    private final Color end;
    GradientPanel(Color start, Color end) { this.start = start; this.end = end; setOpaque(false); }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0, 0, start, getWidth(), getHeight(), end));
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
        g.setColor(new Color(255, 255, 255, 24));
        g.setStroke(new BasicStroke(1f));
        g.drawOval(getWidth() - 190, -75, 250, 250);
        g.drawOval(getWidth() - 145, -30, 160, 160);
        g.dispose();
        super.paintComponent(graphics);
    }
}

class ActionButton extends JButton {
    private final Color normal;
    private final Color hover;
    private final Color foreground;
    private final int radius;

    ActionButton(String text, Color normal, Color hover, Color foreground) {
        super(text);
        this.normal = normal;
        this.hover = hover;
        this.foreground = foreground;
        this.radius = 12;
        setFont(Theme.font(13, Font.BOLD));
        setForeground(foreground);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(11, 16, 11, 16));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorderPainted(false);
        setAlignmentY(Component.CENTER_ALIGNMENT);
    }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(getModel().isRollover() ? hover : normal);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
        g.dispose();
        super.paintComponent(graphics);
    }
}


class SearchField extends javax.swing.JTextField {
    SearchField(String placeholder) {
        setFont(Theme.font(13, Font.PLAIN));
        setForeground(Theme.TEXT);
        setCaretColor(Theme.TEXT);
        setBackground(Theme.SURFACE_2);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1, true),
                new EmptyBorder(10, 13, 10, 13)));
        setPreferredSize(new Dimension(280, 42));
        setToolTipText(placeholder);
    }
}

class DarkTableRenderer extends DefaultTableCellRenderer {
    @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, selected, focused, row, column);
        setBorder(new EmptyBorder(0, 12, 0, 8));
        setFont(Theme.font(12, Font.PLAIN));
        setForeground(selected ? Theme.TEXT : (row % 2 == 0 ? Theme.TEXT : new Color(205, 214, 230)));
        setBackground(selected ? new Color(72, 65, 135) : (row % 2 == 0 ? Theme.SURFACE : new Color(26, 34, 49)));
        return c;
    }
}

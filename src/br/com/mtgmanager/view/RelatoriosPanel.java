package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.CardLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import br.com.mtgmanager.bo.RelatorioBO;
import br.com.mtgmanager.dao.impl.RelatorioDAOImpl;
import br.com.mtgmanager.dto.IndicadoresDTO;
import br.com.mtgmanager.dto.RelatorioItemDTO;
import br.com.mtgmanager.dto.RelatorioJogadorDTO;

/** Tela de relatórios com cartões dimensionados de forma equilibrada e estados vazios explicativos. */
public class RelatoriosPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final RelatorioBO bo = new RelatorioBO(new RelatorioDAOImpl());
    private final JPanel metrics = new JPanel(new java.awt.GridLayout(1, 4, 12, 0));

    private final DefaultTableModel rankingModel = model("Jogador", "Partidas", "Vitórias", "Pontos");
    private final DefaultTableModel commanderModel = model("Comandante", "Identidade", "Decks");
    private final DefaultTableModel validationModel = model("Resultado", "Decks");

    private final JTable ranking = new JTable(rankingModel);
    private final JTable commanders = new JTable(commanderModel);
    private final JTable validations = new JTable(validationModel);

    private final TableCard rankingCard = new TableCard("Ranking de jogadores", ranking,
            "O ranking aparecerá quando houver partidas registradas.");
    private final TableCard commandersCard = new TableCard("Comandantes mais utilizados", commanders,
            "Cadastre decks com comandante para gerar este ranking.");
    private final TableCard validationsCard = new TableCard("Resumo das validações", validations,
            "Valide seus decks para começar a gerar estatísticas.");
    private final ValidationChart chart = new ValidationChart();
    private final JLabel status = new JLabel("Abra esta tela para consultar os relatórios.");

    public RelatoriosPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));
        add(header(), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setOpaque(false);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Relatórios e estatísticas");
        title.setForeground(Theme.TEXT);
        title.setFont(Theme.font(22, Font.BOLD));

        JLabel subtitle = new JLabel("Acompanhe a atividade dos jogadores, os comandantes populares e a situação dos decks.");
        subtitle.setForeground(Theme.MUTED);
        subtitle.setFont(Theme.font(11, Font.PLAIN));

        texts.add(title);
        texts.add(Box.createVerticalStrut(6));
        texts.add(subtitle);

        ActionButton refresh = new ActionButton("Atualizar dados", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        refresh.setToolTipText("Atualizar os indicadores e relatórios do banco de dados");
        refresh.addActionListener(e -> recarregar());

        panel.add(texts, BorderLayout.CENTER);
        panel.add(refresh, BorderLayout.EAST);
        return panel;
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout(0, 13));
        root.setOpaque(false);

        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(700, 90));
        metrics.add(metric("JOGADORES", "—", Theme.ACCENT));
        metrics.add(metric("DECKS ATIVOS", "—", Theme.ACCENT_2));
        metrics.add(metric("CARTAS NA BASE", "—", Theme.GREEN));
        metrics.add(metric("TORNEIOS ATIVOS", "—", new Color(235, 177, 75)));
        root.add(metrics, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weightx = 1;
        c.weighty = 1;
        c.insets = new Insets(0, 0, 11, 6);
        c.gridx = 0;
        c.gridy = 0;
        grid.add(rankingCard, c);

        c.gridx = 1;
        c.insets = new Insets(0, 6, 11, 0);
        grid.add(commandersCard, c);

        c.gridx = 0;
        c.gridy = 1;
        c.insets = new Insets(11, 0, 0, 6);
        grid.add(chartCard(), c);

        c.gridx = 1;
        c.insets = new Insets(11, 6, 0, 0);
        grid.add(validationsCard, c);

        status.setForeground(Theme.MUTED);
        status.setFont(Theme.font(10, Font.PLAIN));
        status.setBorder(BorderFactory.createEmptyBorder(3, 2, 0, 0));

        JPanel center = new JPanel(new BorderLayout(0, 4));
        center.setOpaque(false);
        center.add(grid, BorderLayout.CENTER);
        center.add(status, BorderLayout.SOUTH);
        root.add(center, BorderLayout.CENTER);
        return root;
    }

    private JPanel chartCard() {
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 16, Theme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(15, 16, 14, 16));
        card.setPreferredSize(new Dimension(400, 220));

        JLabel title = cardTitle("Situação das validações");
        JLabel description = new JLabel("Resultado da validação mais recente de cada deck.");
        description.setForeground(Theme.MUTED);
        description.setFont(Theme.font(10, Font.PLAIN));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        heading.add(title);
        heading.add(Box.createVerticalStrut(4));
        heading.add(description);

        chart.setPreferredSize(new Dimension(360, 140));
        card.add(heading, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private static JLabel cardTitle(String value) {
        JLabel label = new JLabel(value);
        label.setForeground(Theme.TEXT);
        label.setFont(Theme.font(12, Font.BOLD));
        return label;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.TEXT);
        table.setFont(Theme.font(11, Font.PLAIN));
        table.setGridColor(Theme.BORDER);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(new Color(72, 65, 135));
        table.setSelectionForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);
        table.setRowMargin(0);

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        }

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setResizingAllowed(true);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setDefaultRenderer(new HeaderRenderer());
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
    }

    private final class TableCard extends RoundedPanel {
        private static final long serialVersionUID = 1L;
        private final JScrollPane scroll;
        private final JTable table;
        private final CardLayout bodyLayout = new CardLayout();
        private final JPanel body = new JPanel(bodyLayout);
        private final JPanel emptyState = new JPanel(new BorderLayout(0, 8));

        TableCard(String title, JTable table, String emptyMessage) {
            super(Theme.SURFACE, 16, Theme.BORDER);
            this.table = table;
            setLayout(new BorderLayout(0, 10));
            setBorder(BorderFactory.createEmptyBorder(15, 16, 14, 16));
            setPreferredSize(new Dimension(400, 220));
            styleTable(table);

            JLabel heading = cardTitle(title);
            add(heading, BorderLayout.NORTH);

            scroll = new JScrollPane(table);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.getViewport().setBackground(Theme.SURFACE);
            scroll.getVerticalScrollBar().setUnitIncrement(16);

            emptyState.setOpaque(false);
            emptyState.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
            JPanel icon = new JPanel() {
                private static final long serialVersionUID = 1L;
                @Override protected void paintComponent(Graphics graphics) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int size = 42;
                    int x = (getWidth() - size) / 2;
                    int y = (getHeight() - size) / 2;
                    g.setColor(new Color(126, 105, 255, 28));
                    g.fillRoundRect(x, y, size, size, 13, 13);
                    g.setColor(new Color(126, 105, 255, 125));
                    g.drawRoundRect(x, y, size, size, 13, 13);
                    g.setColor(Theme.ACCENT_2);
                    g.setStroke(new java.awt.BasicStroke(2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    g.drawRoundRect(x + 11, y + 12, 20, 17, 3, 3);
                    g.drawLine(x + 11, y + 18, x + 31, y + 18);
                    g.drawLine(x + 17, y + 22, x + 17, y + 26);
                    g.drawLine(x + 25, y + 22, x + 25, y + 26);
                    g.dispose();
                }
            };
            icon.setOpaque(false);
            icon.setPreferredSize(new Dimension(60, 60));
            JLabel message = new JLabel("<html><div style='text-align:center;width:270px'>" + emptyMessage + "</div></html>", SwingConstants.CENTER);
            message.setForeground(Theme.MUTED);
            message.setFont(Theme.font(11, Font.PLAIN));
            emptyState.add(icon, BorderLayout.CENTER);
            emptyState.add(message, BorderLayout.SOUTH);

            body.setOpaque(false);
            body.add(scroll, "table");
            body.add(emptyState, "empty");
            add(body, BorderLayout.CENTER);
            updateEmptyState();

            table.getModel().addTableModelListener(e -> updateEmptyState());
        }

        private void updateEmptyState() {
            boolean empty = table.getRowCount() == 0;
            bodyLayout.show(body, empty ? "empty" : "table");
            body.revalidate();
            body.repaint();
        }
    }

    public void recarregar() {
        status.setText("Consultando indicadores e relatórios...");
        UiTasks.run(this, () -> {
            IndicadoresDTO indicators = bo.indicadores();
            List<RelatorioJogadorDTO> playerRanking = bo.rankingJogadores();
            List<RelatorioItemDTO> popularCommanders = bo.comandantesPopulares();
            List<RelatorioItemDTO> validationSummary = bo.validacoes();
            return new ReportData(indicators, playerRanking, popularCommanders, validationSummary);
        }, this::exibir, ex -> {
            status.setText("Não foi possível atualizar os relatórios.");
            Theme.error(this, "Falha ao carregar relatórios", ex.getMessage());
        });
    }

    private void exibir(ReportData data) {
        metrics.removeAll();
        metrics.add(metric("JOGADORES", format(data.indicators.getJogadores()), Theme.ACCENT));
        metrics.add(metric("DECKS ATIVOS", format(data.indicators.getDecks()), Theme.ACCENT_2));
        metrics.add(metric("CARTAS NA BASE", format(data.indicators.getCartas()), Theme.GREEN));
        metrics.add(metric("TORNEIOS ATIVOS", format(data.indicators.getTorneiosAtivos()), new Color(235, 177, 75)));

        rankingModel.setRowCount(0);
        for (RelatorioJogadorDTO item : data.ranking) {
            rankingModel.addRow(new Object[] { item.getJogador(), item.getPartidas(), item.getVitorias(), String.format("%.1f", item.getPontos()) });
        }

        commanderModel.setRowCount(0);
        for (RelatorioItemDTO item : data.commanders) {
            commanderModel.addRow(new Object[] { item.getTitulo(),
                    item.getDetalhe() == null || item.getDetalhe().isBlank() ? "Incolor" : item.getDetalhe(),
                    item.getQuantidade() });
        }

        validationModel.setRowCount(0);
        long approved = 0;
        long rejected = 0;
        for (RelatorioItemDTO item : data.validations) {
            validationModel.addRow(new Object[] { item.getTitulo(), item.getQuantidade() });
            if ("Aprovados".equalsIgnoreCase(item.getTitulo())) approved = item.getQuantidade();
            else rejected = item.getQuantidade();
        }
        chart.setValues(approved, rejected);
        status.setText("Dados atualizados. " + data.ranking.size() + " jogadores no ranking, "
                + data.commanders.size() + " comandantes e " + (approved + rejected) + " decks validados.");
        metrics.revalidate();
        metrics.repaint();
        revalidate();
        repaint();
    }

    private JPanel metric(String title, String value, Color accent) {
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 14, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createEmptyBorder(13, 15, 12, 15));

        JPanel accentLine = new JPanel();
        accentLine.setBackground(accent);
        accentLine.setMaximumSize(new Dimension(Integer.MAX_VALUE, 3));
        accentLine.setPreferredSize(new Dimension(80, 3));
        accentLine.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel caption = new JLabel(title);
        caption.setForeground(Theme.MUTED);
        caption.setFont(Theme.font(8, Font.BOLD));
        caption.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel number = new JLabel(value);
        number.setForeground(accent);
        number.setFont(Theme.font(23, Font.BOLD));
        number.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(accentLine);
        card.add(Box.createVerticalStrut(9));
        card.add(caption);
        card.add(Box.createVerticalStrut(4));
        card.add(number);
        return card;
    }

    private static String format(long value) {
        return String.format("%,d", value);
    }

    private static class ReportData {
        final IndicadoresDTO indicators;
        final List<RelatorioJogadorDTO> ranking;
        final List<RelatorioItemDTO> commanders;
        final List<RelatorioItemDTO> validations;

        ReportData(IndicadoresDTO indicators, List<RelatorioJogadorDTO> ranking,
                List<RelatorioItemDTO> commanders, List<RelatorioItemDTO> validations) {
            this.indicators = indicators;
            this.ranking = ranking;
            this.commanders = commanders;
            this.validations = validations;
        }
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        HeaderRenderer() {
            setHorizontalAlignment(LEFT);
            setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 8));
        }
        @Override public Component getTableCellRendererComponent(JTable table, Object value,
                boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setFont(Theme.font(10, Font.BOLD));
            setForeground(Theme.MUTED);
            setBackground(Theme.SIDEBAR);
            return this;
        }
    }

    private static class ValidationChart extends JPanel {
        private static final long serialVersionUID = 1L;
        private long approved;
        private long rejected;

        ValidationChart() { setOpaque(false); }
        void setValues(long approved, long rejected) {
            this.approved = Math.max(0, approved);
            this.rejected = Math.max(0, rejected);
            repaint();
        }

        @Override protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            long total = approved + rejected;
            if (total == 0) {
                g.setColor(Theme.MUTED);
                g.setFont(Theme.font(11, Font.PLAIN));
                String message = "Ainda não há validações registradas.";
                int textWidth = g.getFontMetrics().stringWidth(message);
                g.drawString(message, Math.max(8, (getWidth() - textWidth) / 2), getHeight() / 2);
                g.dispose();
                return;
            }

            int diameter = Math.min(112, Math.max(76, getHeight() - 14));
            int x = 12;
            int y = Math.max(3, (getHeight() - diameter) / 2);
            double approvedAngle = 360.0 * approved / total;
            g.setColor(Theme.GREEN);
            g.fill(new Arc2D.Double(x, y, diameter, diameter, 90, -approvedAngle, Arc2D.PIE));
            g.setColor(Theme.RED);
            g.fill(new Arc2D.Double(x, y, diameter, diameter, 90 - approvedAngle,
                    -(360.0 - approvedAngle), Arc2D.PIE));
            g.setColor(Theme.SURFACE);
            int inner = (int) (diameter * 0.64);
            g.fillOval(x + (diameter - inner) / 2, y + (diameter - inner) / 2, inner, inner);

            g.setColor(Theme.TEXT);
            g.setFont(Theme.font(18, Font.BOLD));
            String totalText = String.valueOf(total);
            int totalWidth = g.getFontMetrics().stringWidth(totalText);
            g.drawString(totalText, x + (diameter - totalWidth) / 2, y + diameter / 2 + 6);
            g.setFont(Theme.font(9, Font.PLAIN));
            g.setColor(Theme.MUTED);
            String caption = "decks";
            int captionWidth = g.getFontMetrics().stringWidth(caption);
            g.drawString(caption, x + (diameter - captionWidth) / 2, y + diameter / 2 + 20);

            int legendX = x + diameter + 24;
            int legendY = y + 26;
            drawLegend(g, legendX, legendY, Theme.GREEN, "Aprovados", approved, total);
            drawLegend(g, legendX, legendY + 43, Theme.RED, "Reprovados", rejected, total);
            g.dispose();
        }

        private void drawLegend(Graphics2D g, int x, int y, Color color, String label, long value, long total) {
            g.setColor(color);
            g.fillRoundRect(x, y - 9, 9, 9, 4, 4);
            g.setFont(Theme.font(10, Font.BOLD));
            g.setColor(Theme.TEXT);
            g.drawString(label, x + 16, y);
            g.setFont(Theme.font(10, Font.PLAIN));
            g.setColor(Theme.MUTED);
            String detail = value + " decks  •  " + Math.round(value * 100.0 / total) + "%";
            g.drawString(detail, x + 16, y + 16);
        }
    }
}

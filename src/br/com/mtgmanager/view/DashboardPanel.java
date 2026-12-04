package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import br.com.mtgmanager.bo.CartaBO;
import br.com.mtgmanager.dto.CartaDTO;
import br.com.mtgmanager.bo.RelatorioBO;
import br.com.mtgmanager.dao.impl.RelatorioDAOImpl;
import br.com.mtgmanager.dto.IndicadoresDTO;

class DashboardPanel extends JPanel {
    private final CartaBO cartaBO;
    private final Runnable abrirCartas;
    private final java.util.function.Consumer<String> abrirModulo;
    private JLabel cartasValor;
    private JLabel jogadoresValor;
    private JLabel decksValor;
    private JLabel torneiosValor;
    private JPanel recentList;
    private final RelatorioBO relatorioBO = new RelatorioBO(new RelatorioDAOImpl());

    DashboardPanel(CartaBO cartaBO, Runnable abrirCartas, java.util.function.Consumer<String> abrirModulo) {
        this.cartaBO = cartaBO;
        this.abrirCartas = abrirCartas;
        this.abrirModulo = abrirModulo;
        setBackground(Theme.BG);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(4, 32, 28, 34));
        add(conteudo(), BorderLayout.CENTER);
    }

    private JPanel conteudo() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        GradientPanel hero = new GradientPanel(new Color(47, 47, 104), new Color(25, 113, 126));
        hero.setLayout(new BorderLayout(15, 0));
        hero.setBorder(BorderFactory.createEmptyBorder(27, 30, 27, 30));
        hero.setPreferredSize(new Dimension(900, 168));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 168));
        JPanel heroText = new JPanel(); heroText.setOpaque(false); heroText.setLayout(new BoxLayout(heroText, BoxLayout.Y_AXIS));
        JLabel tag = new JLabel("SEU HUB DE MAGIC: THE GATHERING"); tag.setFont(Theme.font(9, Font.BOLD)); tag.setForeground(new Color(199, 207, 255));
        JLabel headline = new JLabel("Seu multiverso, em ordem."); headline.setFont(Theme.font(27, Font.BOLD)); headline.setForeground(Color.WHITE);
        JLabel sub = new JLabel("Organize cartas, monte decks e prepare sua próxima liga."); sub.setFont(Theme.font(12, Font.PLAIN)); sub.setForeground(new Color(222, 231, 246));
        heroText.add(tag); heroText.add(Box.createVerticalStrut(8)); heroText.add(headline); heroText.add(Box.createVerticalStrut(6)); heroText.add(sub);
        ActionButton action = new ActionButton("Explorar cartas  →", new Color(255,255,255,35), new Color(255,255,255,55), Color.WHITE);
        action.addActionListener(e -> abrirCartas.run());
        hero.add(heroText, BorderLayout.CENTER); hero.add(action, BorderLayout.EAST);
        body.add(hero);
        body.add(Box.createVerticalStrut(22));

        JPanel metrics = new JPanel(new GridLayout(1, 4, 14, 0)); metrics.setOpaque(false); metrics.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        MetricCard cards = new MetricCard("cards", "CARTAS NO CATÁLOGO", "—", "Base de cartas", Theme.ACCENT);
        cartasValor = cards.getValueLabel();
        metrics.add(cards);
        MetricCard players = new MetricCard("users", "JOGADORES", "—", "Participantes cadastrados", Theme.ACCENT_2);
        jogadoresValor = players.getValueLabel();
        metrics.add(players);
        MetricCard decks = new MetricCard("decks", "DECKS MONTADOS", "—", "Listas ativas", new Color(220, 161, 87));
        decksValor = decks.getValueLabel();
        metrics.add(decks);
        MetricCard tournaments = new MetricCard("trophy", "TORNEIOS", "—", "Eventos planejados/ativos", new Color(224, 111, 139));
        torneiosValor = tournaments.getValueLabel();
        metrics.add(tournaments);
        body.add(metrics);
        body.add(Box.createVerticalStrut(24));

        JPanel lower = new JPanel(new GridLayout(1, 2, 15, 0)); lower.setOpaque(false); lower.setPreferredSize(new Dimension(900, 300)); lower.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));
        lower.add(criarRecentes());
        lower.add(criarAcessos());
        body.add(lower);
        return body;
    }

    private JPanel criarRecentes() {
        RoundedPanel panel = new RoundedPanel(Theme.SURFACE, 18, Theme.BORDER);
        panel.setLayout(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JPanel header = new JPanel(new BorderLayout()); header.setOpaque(false);
        JLabel title = new JLabel("Biblioteca de cartas"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(15, Font.BOLD));
        JButton seeAll = textButton("Ver catálogo →"); seeAll.addActionListener(e -> abrirCartas.run());
        header.add(title, BorderLayout.WEST); header.add(seeAll, BorderLayout.EAST);
        recentList = new JPanel(); recentList.setOpaque(false); recentList.setLayout(new BoxLayout(recentList, BoxLayout.Y_AXIS));
        panel.add(header, BorderLayout.NORTH); panel.add(recentList, BorderLayout.CENTER);
        return panel;
    }

    private JPanel criarAcessos() {
        RoundedPanel panel = new RoundedPanel(Theme.SURFACE, 18, Theme.BORDER);
        panel.setLayout(new BorderLayout(0, 13));
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel title = new JLabel("Acesso rápido"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(15, Font.BOLD));
        JPanel links = new JPanel(); links.setOpaque(false); links.setLayout(new BoxLayout(links, BoxLayout.Y_AXIS));
        links.add(quickLink("cards", "Cadastrar uma carta", "Adicione cartas ao catálogo", "cartas", Theme.ACCENT));
        links.add(Box.createVerticalStrut(10));
        links.add(quickLink("decks", "Montar um deck", "Organize uma lista de 100 cartas", "decks", Theme.ACCENT_2));
        links.add(Box.createVerticalStrut(10));
        links.add(quickLink("shield-check", "Validar deck", "Confira as regras de Commander", "validacao", new Color(220,161,87)));
        links.add(Box.createVerticalStrut(10));
        links.add(quickLink("trophy", "Criar torneio", "Prepare um novo evento", "torneios", new Color(224,111,139)));
        panel.add(title, BorderLayout.NORTH); panel.add(links, BorderLayout.CENTER);
        return panel;
    }

    private JPanel quickLink(String icon, String title, String subtitle, String page, Color accent) {
        JPanel item = new JPanel(new BorderLayout(12, 0)); item.setOpaque(false); item.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        RoundedPanel iconPanel = new RoundedPanel(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28), 11);
        iconPanel.setPreferredSize(new Dimension(42, 42)); iconPanel.setLayout(new BorderLayout());
        JLabel glyph = new JLabel(); glyph.setHorizontalAlignment(SwingConstants.CENTER); glyph.setVerticalAlignment(SwingConstants.CENTER);
        glyph.setIcon(new MtgIcon(icon, accent, 20));
        iconPanel.add(glyph, BorderLayout.CENTER);
        JPanel texts = new JPanel(); texts.setOpaque(false); texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(title); name.setForeground(Theme.TEXT); name.setFont(Theme.font(12, Font.BOLD));
        JLabel desc = new JLabel(subtitle); desc.setForeground(Theme.MUTED); desc.setFont(Theme.font(10, Font.PLAIN));
        texts.add(name); texts.add(Box.createVerticalStrut(4)); texts.add(desc);
        JLabel arrow = new JLabel("›"); arrow.setForeground(Theme.MUTED); arrow.setFont(Theme.font(23, Font.PLAIN));
        item.add(iconPanel, BorderLayout.WEST); item.add(texts, BorderLayout.CENTER); item.add(arrow, BorderLayout.EAST);
        item.addMouseListener(new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { abrirModulo.accept(page); } });
        item.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        return item;
    }

    private JButton textButton(String text) {
        JButton button = new JButton(text); button.setFont(Theme.font(10, Font.BOLD)); button.setForeground(Theme.ACCENT_2);
        button.setContentAreaFilled(false); button.setBorderPainted(false); button.setFocusPainted(false); button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    void recarregar() {
        if (cartasValor == null || recentList == null) return;
        UiTasks.run(this, () -> {
            IndicadoresDTO indicadores = relatorioBO.indicadores();
            List<CartaDTO> cartas = cartaBO.listarRecentes(5);
            return new DashboardData(indicadores, cartas);
        }, data -> {
            cartasValor.setText(String.format("%,d", data.indicadores.getCartas()));
            jogadoresValor.setText(String.valueOf(data.indicadores.getJogadores()));
            decksValor.setText(String.valueOf(data.indicadores.getDecks()));
            torneiosValor.setText(String.valueOf(data.indicadores.getTorneiosAtivos()));
            recentList.removeAll();
            for (CartaDTO carta : data.cartas) {
                recentList.add(cardRow(carta));
                recentList.add(Box.createVerticalStrut(4));
            }
            if (data.cartas.isEmpty()) recentList.add(emptyRow("Nenhuma carta cadastrada ainda."));
            recentList.revalidate();
            recentList.repaint();
        }, ex -> {
            cartasValor.setText("—");
            jogadoresValor.setText("—");
            decksValor.setText("—");
            torneiosValor.setText("—");
            recentList.removeAll();
            recentList.add(emptyRow("Não foi possível carregar os indicadores."));
            recentList.revalidate();
            recentList.repaint();
        });
    }

    private static class DashboardData {
        final IndicadoresDTO indicadores;
        final List<CartaDTO> cartas;
        DashboardData(IndicadoresDTO indicadores, List<CartaDTO> cartas) {
            this.indicadores = indicadores;
            this.cartas = cartas;
        }
    }

    private JPanel cardRow(CartaDTO card) {
        JPanel row = new JPanel(new BorderLayout(10, 0)); row.setOpaque(false); row.setBorder(BorderFactory.createEmptyBorder(7, 0, 7, 0));
        RoundedPanel glyphPanel = new RoundedPanel(new Color(126,105,255,28), 9); glyphPanel.setPreferredSize(new Dimension(34,34)); glyphPanel.setLayout(new BorderLayout());
        JLabel glyph = new JLabel(); glyph.setHorizontalAlignment(SwingConstants.CENTER); glyph.setVerticalAlignment(SwingConstants.CENTER);
        glyph.setIcon(new MtgIcon("cards", Theme.ACCENT_2, 17));
        glyphPanel.add(glyph, BorderLayout.CENTER);
        JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel name = new JLabel(card.getNomeIngles()); name.setForeground(Theme.TEXT); name.setFont(Theme.font(11, Font.BOLD));
        JLabel type = new JLabel(card.getTipoCarta()); type.setForeground(Theme.MUTED); type.setFont(Theme.font(9, Font.PLAIN));
        text.add(name); text.add(Box.createVerticalStrut(3)); text.add(type);
        JLabel colors = new JLabel(card.getIdentidadeCor() == null || card.getIdentidadeCor().isBlank() ? "C" : card.getIdentidadeCor());
        colors.setForeground(Theme.ACCENT_2); colors.setFont(Theme.font(10, Font.BOLD));
        row.add(glyphPanel, BorderLayout.WEST); row.add(text, BorderLayout.CENTER); row.add(colors, BorderLayout.EAST);
        return row;
    }

    private JPanel emptyRow(String text) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT)); row.setOpaque(false);
        JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); label.setFont(Theme.font(11, Font.PLAIN)); row.add(label); return row;
    }
}

class MetricCard extends RoundedPanel {
    private final JLabel valueLabel;
    MetricCard(String icon, String title, String value, String footer, Color accent) {
        super(Theme.SURFACE, 16, Theme.BORDER);
        setLayout(new BorderLayout(10, 0)); setBorder(BorderFactory.createEmptyBorder(15, 16, 13, 16));
        JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel caption = new JLabel(title); caption.setForeground(Theme.MUTED); caption.setFont(Theme.font(9, Font.BOLD));
        valueLabel = new JLabel(value); valueLabel.setForeground(Theme.TEXT); valueLabel.setFont(Theme.font(value.equals("Em breve") ? 17 : 25, Font.BOLD));
        JLabel detail = new JLabel(footer); detail.setForeground(Theme.MUTED); detail.setFont(Theme.font(9, Font.PLAIN));
        text.add(caption); text.add(Box.createVerticalStrut(7)); text.add(valueLabel); text.add(Box.createVerticalStrut(4)); text.add(detail);
        RoundedPanel badge = new RoundedPanel(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 30), 12);
        badge.setPreferredSize(new Dimension(39, 39)); badge.setMaximumSize(new Dimension(39,39)); badge.setLayout(new BorderLayout());
        JLabel glyph = new JLabel(); glyph.setHorizontalAlignment(SwingConstants.CENTER); glyph.setVerticalAlignment(SwingConstants.CENTER);
        glyph.setIcon(new MtgIcon(icon, accent, 21));
        badge.add(glyph, BorderLayout.CENTER);
        add(text, BorderLayout.CENTER); add(badge, BorderLayout.EAST);
    }
    JLabel getValueLabel() { return valueLabel; }
}

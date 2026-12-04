package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.JFrame;

import br.com.mtgmanager.bo.CartaBO;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.impl.CartaDAOImpl;
import br.com.mtgmanager.dto.CartaDTO;

public class MainFrame extends JFrame {
    private final CartaBO cartaBO;
    private final CardLayout pageLayout = new CardLayout();
    private final JPanel pageHost = new JPanel(pageLayout);
    private final JLabel pageTitle = new JLabel("Visão geral");
    private final JLabel dbStatus = new JLabel("Verificando banco...");
    private final JLabel dbDot = new JLabel("●");
    private final SidebarNavButton[] navButtons = new SidebarNavButton[7];
    private DashboardPanel dashboard;
    private CartasPanel cartasPanel;
    private JogadoresPanel jogadoresPanel;
    private DecksPanel decksPanel;
    private ValidacaoPanel validacaoPanel;
    private TorneiosPanel torneiosPanel;
    private RelatoriosPanel relatoriosPanel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.setup();
            new MainFrame().setVisible(true);
        });
    }

    public MainFrame() {
        super("MTG Manager | Centro de comando");
        Theme.setup();
        cartaBO = new CartaBO(new CartaDAOImpl());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 740));
        setSize(1280, 840);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout());

        add(criarSidebar(), BorderLayout.WEST);
        add(criarAreaPrincipal(), BorderLayout.CENTER);

        dashboard = new DashboardPanel(cartaBO, this::abrirCartas, this::mostrarModulo);
        cartasPanel = new CartasPanel(cartaBO, this::atualizarDashboard);
        jogadoresPanel = new JogadoresPanel(this::atualizarDashboard);
        decksPanel = new DecksPanel(this::atualizarDashboard);
        validacaoPanel = new ValidacaoPanel();
        torneiosPanel = new TorneiosPanel();
        relatoriosPanel = new RelatoriosPanel();
        pageHost.add(dashboard, "dashboard");
        pageHost.add(cartasPanel, "cartas");
        pageHost.add(jogadoresPanel, "jogadores");
        pageHost.add(decksPanel, "decks");
        pageHost.add(validacaoPanel, "validacao");
        pageHost.add(torneiosPanel, "torneios");
        pageHost.add(relatoriosPanel, "relatorios");

        abrirPagina("dashboard", "Visão geral", 0);
        verificarConexao();
    }

    private JPanel criarSidebar() {
        JPanel side = new JPanel();
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(250, 0));
        side.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER));
        side.setLayout(new BorderLayout());

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setBorder(BorderFactory.createEmptyBorder(25, 18, 18, 18));
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        RoundedPanel emblem = new RoundedPanel(Theme.ACCENT, 13);
        emblem.setPreferredSize(new Dimension(42, 42));
        emblem.setLayout(new BorderLayout());
        JLabel m = new JLabel("M", SwingConstants.CENTER);
        m.setFont(Theme.font(23, Font.BOLD));
        m.setForeground(Color.WHITE);
        emblem.add(m);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel name = new JLabel("MTG MANAGER");
        name.setFont(Theme.font(15, Font.BOLD));
        name.setForeground(Theme.TEXT);
        JLabel sub = new JLabel("CARD & TOURNAMENT HUB");
        sub.setFont(Theme.font(8, Font.BOLD));
        sub.setForeground(Theme.MUTED);
        brandText.add(name); brandText.add(Box.createVerticalStrut(3)); brandText.add(sub);
        brand.add(emblem); brand.add(brandText);
        top.add(brand);
        top.add(Box.createVerticalStrut(34));
        top.add(sectionLabel("WORKSPACE"));
        top.add(Box.createVerticalStrut(9));
        addNav(top, 0, SidebarNavIcon.Type.HOME, "Visão geral", "dashboard");
        addNav(top, 1, SidebarNavIcon.Type.CARD, "Cartas", "cartas");
        addNav(top, 2, SidebarNavIcon.Type.USERS, "Jogadores", "jogadores");
        addNav(top, 3, SidebarNavIcon.Type.DECK, "Decks", "decks");
        top.add(Box.createVerticalStrut(22));
        top.add(sectionLabel("COMPETITIVO"));
        top.add(Box.createVerticalStrut(9));
        addNav(top, 4, SidebarNavIcon.Type.VALIDATION, "Validação", "validacao");
        addNav(top, 5, SidebarNavIcon.Type.TOURNAMENT, "Torneios", "torneios");
        addNav(top, 6, SidebarNavIcon.Type.REPORTS, "Relatórios", "relatorios");

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createEmptyBorder(15, 18, 22, 18));
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        RoundedPanel dbCard = new RoundedPanel(Theme.SURFACE, 14, Theme.BORDER);
        dbCard.setLayout(new BorderLayout(9, 0));
        dbCard.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        dbDot.setForeground(new Color(237, 179, 87));
        dbDot.setFont(Theme.font(14, Font.BOLD));
        JPanel dbText = new JPanel();
        dbText.setOpaque(false);
        dbText.setLayout(new BoxLayout(dbText, BoxLayout.Y_AXIS));
        JLabel dbCaption = new JLabel("DATABASE STATUS");
        dbCaption.setFont(Theme.font(8, Font.BOLD));
        dbCaption.setForeground(Theme.MUTED);
        dbStatus.setFont(Theme.font(11, Font.BOLD));
        dbStatus.setForeground(Theme.TEXT);
        dbText.add(dbCaption); dbText.add(Box.createVerticalStrut(4)); dbText.add(dbStatus);
        dbCard.add(dbDot, BorderLayout.WEST); dbCard.add(dbText, BorderLayout.CENTER);
        bottom.add(dbCard);
        bottom.add(Box.createVerticalStrut(15));
        JLabel version = new JLabel("MTG MANAGER  •  V1.0");
        version.setFont(Theme.font(9, Font.BOLD));
        version.setForeground(new Color(91, 105, 128));
        version.setAlignmentX(LEFT_ALIGNMENT);
        bottom.add(version);

        side.add(top, BorderLayout.NORTH);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(Theme.font(9, Font.BOLD));
        label.setForeground(new Color(103, 118, 143));
        label.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        return label;
    }

    private void addNav(JPanel parent, int index, SidebarNavIcon.Type icon, String text, String page) {
        SidebarNavButton button = new SidebarNavButton(icon, text);
        navButtons[index] = button;
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.addActionListener(e -> {
            String title = switch (page) {
                case "dashboard" -> "Visão geral";
                case "cartas" -> "Biblioteca de cartas";
                case "jogadores" -> "Jogadores";
                case "decks" -> "Decks";
                case "validacao" -> "Validação de decks";
                case "torneios" -> "Torneios";
                default -> "Relatórios";
            };
            abrirPagina(page, title, index);
        });
        parent.add(button);
        parent.add(Box.createVerticalStrut(3));
    }

    private JPanel criarAreaPrincipal() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(criarTopbar(), BorderLayout.NORTH);
        pageHost.setBackground(Theme.BG);
        root.add(pageHost, BorderLayout.CENTER);
        return root;
    }

    private JPanel criarTopbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createEmptyBorder(24, 32, 18, 34));
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel eyebrow = new JLabel("MTG MANAGER  /  WORKSPACE");
        eyebrow.setFont(Theme.font(9, Font.BOLD));
        eyebrow.setForeground(Theme.MUTED);
        pageTitle.setFont(Theme.font(23, Font.BOLD));
        pageTitle.setForeground(Theme.TEXT);
        left.add(eyebrow); left.add(Box.createVerticalStrut(5)); left.add(pageTitle);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        RoundedPanel badge = new RoundedPanel(Theme.SURFACE, 12, Theme.BORDER);
        badge.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 9));
        JLabel circle = new JLabel("●"); circle.setForeground(Theme.ACCENT_2); circle.setFont(Theme.font(9, Font.BOLD));
        JLabel env = new JLabel("AZURE SQL DATABASE"); env.setFont(Theme.font(9, Font.BOLD)); env.setForeground(Theme.MUTED);
        badge.add(circle); badge.add(env);
        RoundedPanel avatar = new RoundedPanel(new Color(45, 51, 83), 12);
        avatar.setPreferredSize(new Dimension(38, 38));
        avatar.setLayout(new BorderLayout());
        JLabel avatarText = new JLabel("P", SwingConstants.CENTER); avatarText.setForeground(Theme.TEXT); avatarText.setFont(Theme.font(14, Font.BOLD));
        avatar.add(avatarText);
        right.add(badge); right.add(avatar);
        bar.add(left, BorderLayout.WEST); bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void abrirPagina(String page, String title, int selectedIndex) {
        pageTitle.setText(title);
        for (int i = 0; i < navButtons.length; i++) navButtons[i].setSelectedState(i == selectedIndex);
        pageLayout.show(pageHost, page);
        switch (page) {
            case "cartas" -> cartasPanel.recarregar();
            case "jogadores" -> jogadoresPanel.recarregar();
            case "decks" -> decksPanel.recarregar();
            case "validacao" -> validacaoPanel.recarregar();
            case "torneios" -> torneiosPanel.recarregar();
            case "relatorios" -> relatoriosPanel.recarregar();
            case "dashboard" -> atualizarDashboard();
        }
    }

    private void abrirCartas() { abrirPagina("cartas", "Biblioteca de cartas", 1); }
    private void mostrarModulo(String nome) {
        switch (nome) {
            case "jogadores" -> abrirPagina("jogadores", "Jogadores", 2);
            case "decks" -> abrirPagina("decks", "Decks", 3);
            case "validacao" -> abrirPagina("validacao", "Validação de decks", 4);
            case "torneios" -> abrirPagina("torneios", "Torneios", 5);
            case "relatorios" -> abrirPagina("relatorios", "Relatórios", 6);
            default -> abrirCartas();
        }
    }

    private void atualizarDashboard() {
        if (dashboard != null) dashboard.recarregar();
    }

    private void verificarConexao() {
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() {
                try (Connection ignored = Conexao.obterConexao()) { return true; }
                catch (SQLException e) { return false; }
            }
            @Override protected void done() {
                try {
                    boolean connected = get();
                    dbDot.setForeground(connected ? Theme.GREEN : Theme.RED);
                    dbStatus.setText(connected ? "SQL Server conectado" : "Banco indisponível");
                } catch (Exception e) {
                    dbDot.setForeground(Theme.RED);
                    dbStatus.setText("Falha na conexão");
                }
            }
        }.execute();
    }
}

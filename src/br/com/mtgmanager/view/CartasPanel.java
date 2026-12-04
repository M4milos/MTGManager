package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

import br.com.mtgmanager.bo.CartaBO;
import br.com.mtgmanager.dto.CartaDTO;

class CartasPanel extends JPanel {
    private static final int PAGE_SIZE = 60;
    private final CartaBO cartaBO;
    private final Runnable onChanged;
    private DefaultTableModel model;
    private JTable table;
    private final SearchField search;
    private final JLabel countLabel = new JLabel("Preparando catálogo...");
    private final JLabel pageLabel = new JLabel("Página 1");
    private final AtomicLong requestSequence = new AtomicLong();
    private List<CartaDTO> cartas = new ArrayList<>();
    private int pageIndex;
    private int total;
    private ActionButton editButton;
    private ActionButton deleteButton;
    private ActionButton previousButton;
    private ActionButton nextButton;
    private final Timer searchTimer;

    CartasPanel(CartaBO cartaBO, Runnable onChanged) {
        this.cartaBO = cartaBO;
        this.onChanged = onChanged == null ? () -> { } : onChanged;
        setBackground(Theme.BG);
        setBorder(BorderFactory.createEmptyBorder(4, 32, 28, 34));
        setLayout(new BorderLayout(0, 18));
        search = new SearchField("Buscar por nome, tipo ou identidade de cor...");
        searchTimer = new Timer(400, e -> { pageIndex = 0; carregarPagina(); });
        searchTimer.setRepeats(false);
        add(criarCabecalho(), BorderLayout.NORTH);
        add(criarConteudo(), BorderLayout.CENTER);
    }

    private JPanel criarCabecalho() {
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Catálogo de cartas");
        title.setForeground(Theme.TEXT);
        title.setFont(Theme.font(20, Font.BOLD));
        JLabel sub = new JLabel("Pesquise na base completa sem carregar milhares de cartas de uma vez.");
        sub.setForeground(Theme.MUTED);
        sub.setFont(Theme.font(11, Font.PLAIN));
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(5));
        titleBox.add(sub);
        ActionButton addButton = new ActionButton("＋  Nova carta", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        addButton.addActionListener(e -> abrirFormulario(null));
        heading.add(titleBox, BorderLayout.WEST);
        heading.add(addButton, BorderLayout.EAST);
        return heading;
    }

    private JPanel criarConteudo() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setOpaque(false);
        JPanel tools = new JPanel(new BorderLayout(10, 0));
        tools.setOpaque(false);
        search.setPreferredSize(new Dimension(430, 42));
        JPanel searchWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        searchWrap.setOpaque(false);
        searchWrap.add(search);
        JPanel rightTools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightTools.setOpaque(false);
        editButton = new ActionButton("Editar", Theme.SURFACE_2, new Color(55, 67, 91), Theme.TEXT);
        deleteButton = new ActionButton("Excluir", new Color(78, 38, 52), new Color(104, 45, 62), new Color(255, 173, 183));
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        editButton.addActionListener(e -> editarSelecionada());
        deleteButton.addActionListener(e -> excluirSelecionada());
        JButton refresh = new JButton("↻ Atualizar");
        refresh.setFont(Theme.font(11, Font.BOLD));
        refresh.setForeground(Theme.MUTED);
        refresh.setContentAreaFilled(false);
        refresh.setBorderPainted(false);
        refresh.setFocusPainted(false);
        refresh.addActionListener(e -> carregarPagina());
        rightTools.add(editButton);
        rightTools.add(deleteButton);
        rightTools.add(refresh);
        tools.add(searchWrap, BorderLayout.WEST);
        tools.add(rightTools, BorderLayout.EAST);

        model = new DefaultTableModel(new Object[] {"ID", "NOME DA CARTA", "NOME LOCALIZADO", "TIPO", "IDENTIDADE", "TERRENO", "COMANDANTE", "LIMITE"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(43);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.TEXT);
        table.setFont(Theme.font(12, Font.PLAIN));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.getTableHeader().setPreferredSize(new Dimension(0, 40));
        table.getTableHeader().setFont(Theme.font(9, Font.BOLD));
        table.getTableHeader().setBackground(Theme.SIDEBAR);
        table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
        table.setDefaultRenderer(Object.class, new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(48);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(180);
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                boolean selected = table.getSelectedRow() >= 0;
                editButton.setEnabled(selected);
                deleteButton.setEnabled(selected);
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editarSelecionada();
            }
        });

        RoundedPanel tableCard = new RoundedPanel(Theme.SURFACE, 18, Theme.BORDER);
        tableCard.setLayout(new BorderLayout());
        tableCard.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        scroll.getVerticalScrollBar().setUnitIncrement(14);
        tableCard.add(scroll, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        countLabel.setForeground(Theme.MUTED);
        countLabel.setFont(Theme.font(10, Font.PLAIN));
        JPanel paging = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        paging.setOpaque(false);
        pageLabel.setForeground(Theme.MUTED);
        pageLabel.setFont(Theme.font(10, Font.BOLD));
        previousButton = new ActionButton("‹ Anterior", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        nextButton = new ActionButton("Próxima ›", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        previousButton.addActionListener(e -> { if (pageIndex > 0) { pageIndex--; carregarPagina(); } });
        nextButton.addActionListener(e -> { if ((pageIndex + 1) * PAGE_SIZE < total) { pageIndex++; carregarPagina(); } });
        paging.add(previousButton);
        paging.add(pageLabel);
        paging.add(nextButton);
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(paging, BorderLayout.EAST);

        root.add(tools, BorderLayout.NORTH);
        root.add(tableCard, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { agendarPesquisa(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { agendarPesquisa(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { agendarPesquisa(); }
        });
        return root;
    }

    private void agendarPesquisa() {
        pageIndex = 0;
        searchTimer.restart();
    }

    void recarregar() {
        pageIndex = 0;
        carregarPagina();
    }

    private void carregarPagina() {
        String termo = search.getText().trim();
        int paginaSolicitada = pageIndex;
        long request = requestSequence.incrementAndGet();
        countLabel.setText("Buscando cartas...");
        previousButton.setEnabled(false);
        nextButton.setEnabled(false);
        UiTasks.run(this, () -> new PaginaCartas(
                cartaBO.pesquisarPaginado(termo, paginaSolicitada, PAGE_SIZE),
                cartaBO.contar(termo)), resultado -> {
            if (request != requestSequence.get()) return;
            cartas = resultado.cartas;
            total = resultado.total;
            model.setRowCount(0);
            for (CartaDTO c : cartas) {
                model.addRow(new Object[] {c.getId(), c.getNomeIngles(), valor(c.getNomeLocalizado()), c.getTipoCarta(),
                        c.getIdentidadeCor() == null || c.getIdentidadeCor().isBlank() ? "Colorless" : c.getIdentidadeCor(),
                        c.isTerrenoBasico() ? "Sim" : "Não", c.isPodeSerComandante() ? "Sim" : "Não", c.getLimiteCopias()});
            }
            countLabel.setText(total + " cartas encontradas • exibindo " + cartas.size() + " por página");
            pageLabel.setText("Página " + (pageIndex + 1) + " de " + Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE)));
            previousButton.setEnabled(pageIndex > 0);
            nextButton.setEnabled((pageIndex + 1) * PAGE_SIZE < total);
            editButton.setEnabled(false);
            deleteButton.setEnabled(false);
        }, ex -> {
            if (request == requestSequence.get()) {
                countLabel.setText("Não foi possível carregar o catálogo.");
                Theme.error(this, "Falha ao carregar catálogo", ex.getMessage());
            }
        });
    }

    private static class PaginaCartas {
        final List<CartaDTO> cartas;
        final int total;
        PaginaCartas(List<CartaDTO> cartas, int total) { this.cartas = cartas; this.total = total; }
    }

    private String valor(String text) { return text == null || text.isBlank() ? "—" : text; }

    private CartaDTO cartaSelecionada() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) return null;
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(viewRow), 0)).longValue();
        return cartas.stream().filter(c -> c.getId() == id).findFirst().orElse(null);
    }

    private void abrirFormulario(CartaDTO carta) {
        CartaFormDialog dialog = new CartaFormDialog(SwingUtilities.getWindowAncestor(this), carta);
        dialog.setVisible(true);
        if (!dialog.isSalvo()) return;
        CartaDTO dados = dialog.getCarta();
        UiTasks.run(this, () -> {
            if (carta == null) cartaBO.cadastrar(dados);
            else cartaBO.atualizar(dados);
            return Boolean.TRUE;
        }, ignored -> {
            recarregar();
            onChanged.run();
            Theme.success(this, "Tudo certo", carta == null
                    ? "Carta cadastrada com sucesso!" : "Carta atualizada com sucesso!");
        }, ex -> Theme.warning(this, "Não foi possível salvar", ex.getMessage()));
    }

    private void editarSelecionada() {
        CartaDTO selecionada = cartaSelecionada();
        if (selecionada != null) abrirFormulario(selecionada);
    }

    private void excluirSelecionada() {
        CartaDTO selecionada = cartaSelecionada();
        if (selecionada == null) return;
        if (!Theme.confirm(this, "Confirmar exclusão",
                "Deseja realmente excluir a carta \"" + selecionada.getNomeIngles() + "\"?",
                "Cartas relacionadas a decks ou validações podem impedir a exclusão.",
                "Excluir carta", "Cancelar")) return;
        UiTasks.run(this, () -> { cartaBO.excluir(selecionada.getId()); return Boolean.TRUE; }, ignored -> {
            recarregar();
            onChanged.run();
            Theme.success(this, "Carta excluída", "A carta foi removida do catálogo.");
        }, ex -> Theme.error(this, "Falha ao excluir", "Não foi possível excluir a carta. " + ex.getMessage()));
    }
}

class CartaFormDialog extends JDialog {
    private final JTextField nome = new JTextField();
    private final JTextField localizado = new JTextField();
    private final JTextField tipo = new JTextField();
    private final JTextField identidade = new JTextField();
    private final JCheckBox terreno = new JCheckBox("É terreno básico");
    private final JCheckBox comandante = new JCheckBox("Pode ser comandante");
    private final JTextField limite = new JTextField("1");
    private final CartaDTO original;
    private boolean salvo;

    CartaFormDialog(java.awt.Window owner, CartaDTO carta) {
        super(owner, carta == null ? "Cadastrar carta" : "Editar carta", ModalityType.APPLICATION_MODAL);
        this.original = carta;
        setSize(560, 590); setMinimumSize(new Dimension(530, 560)); setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG); setLayout(new BorderLayout());
        JPanel root = new JPanel(); root.setOpaque(false); root.setBorder(BorderFactory.createEmptyBorder(23, 25, 20, 25)); root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(carta == null ? "Adicionar ao catálogo" : "Editar dados da carta"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(21, Font.BOLD));
        JLabel sub = new JLabel("Preencha as informações utilizadas na validação dos decks."); sub.setForeground(Theme.MUTED); sub.setFont(Theme.font(11, Font.PLAIN));
        root.add(title); root.add(Box.createVerticalStrut(5)); root.add(sub); root.add(Box.createVerticalStrut(20));
        root.add(field("Nome em inglês *", nome, "Ex.: Sol Ring")); root.add(Box.createVerticalStrut(12));
        root.add(field("Nome localizado", localizado, "Ex.: Anel Solar")); root.add(Box.createVerticalStrut(12));
        root.add(field("Tipo da carta *", tipo, "Ex.: Artifact, Legendary Creature...")); root.add(Box.createVerticalStrut(12));
        root.add(field("Identidade de cor", identidade, "Use W, U, B, R e G. Ex.: UB")); root.add(Box.createVerticalStrut(12));
        root.add(field("Limite de cópias *", limite, "Ex.: 1 (terrenos básicos normalmente usam 99)")); root.add(Box.createVerticalStrut(13));
        JPanel checks = new JPanel(new GridLayout(1, 2, 8, 0)); checks.setOpaque(false);
        configurarCheck(terreno); configurarCheck(comandante); checks.add(terreno); checks.add(comandante); root.add(checks);
        root.add(Box.createVerticalGlue());
        if (carta != null) preencher(carta);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0)); buttons.setOpaque(false); buttons.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, new Color(55,67,91), Theme.TEXT);
        ActionButton save = new ActionButton("Salvar carta", Theme.ACCENT, new Color(145,128,255), Color.WHITE);
        cancel.addActionListener(e -> dispose()); save.addActionListener(e -> salvar());
        buttons.add(cancel); buttons.add(save);
        JPanel wrapper = new JPanel(new BorderLayout()); wrapper.setOpaque(false); wrapper.setBorder(BorderFactory.createEmptyBorder(0, 25, 22, 25)); wrapper.add(buttons, BorderLayout.EAST);
        add(root, BorderLayout.CENTER); add(wrapper, BorderLayout.SOUTH);
    }

    private JPanel field(String label, JTextField input, String placeholder) {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(label); title.setFont(Theme.font(10, Font.BOLD)); title.setForeground(Theme.MUTED);
        input.setFont(Theme.font(12, Font.PLAIN)); input.setForeground(Theme.TEXT); input.setCaretColor(Theme.TEXT); input.setBackground(Theme.SURFACE_2);
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER, 1, true), BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        input.setPreferredSize(new Dimension(450, 39)); input.setMaximumSize(new Dimension(Integer.MAX_VALUE, 39)); input.setToolTipText(placeholder);
        panel.add(title); panel.add(Box.createVerticalStrut(5)); panel.add(input); return panel;
    }

    private void configurarCheck(JCheckBox check) {
        check.setOpaque(false); check.setForeground(Theme.TEXT); check.setFont(Theme.font(11, Font.PLAIN)); check.setFocusPainted(false);
    }

    private void preencher(CartaDTO carta) {
        nome.setText(carta.getNomeIngles()); localizado.setText(carta.getNomeLocalizado() == null ? "" : carta.getNomeLocalizado());
        tipo.setText(carta.getTipoCarta()); identidade.setText(carta.getIdentidadeCor()); terreno.setSelected(carta.isTerrenoBasico());
        comandante.setSelected(carta.isPodeSerComandante()); limite.setText(String.valueOf(carta.getLimiteCopias()));
    }

    private void salvar() {
        try {
            int max = Integer.parseInt(limite.getText().trim());
            if (nome.getText().isBlank() || tipo.getText().isBlank()) throw new IllegalArgumentException("Informe o nome em inglês e o tipo da carta.");
            CartaDTO carta = new CartaDTO();
            if (original != null) carta.setId(original.getId());
            carta.setNomeIngles(nome.getText()); carta.setNomeLocalizado(localizado.getText().isBlank() ? null : localizado.getText().trim());
            carta.setTipoCarta(tipo.getText()); carta.setIdentidadeCor(identidade.getText()); carta.setTerrenoBasico(terreno.isSelected());
            carta.setPodeSerComandante(comandante.isSelected()); carta.setLimiteCopias(max);
            resultado = carta; salvo = true; dispose();
        } catch (NumberFormatException ex) {
            Theme.warning(this, "Campo inválido", "O limite de cópias deve ser um número inteiro.");
        } catch (IllegalArgumentException ex) {
            Theme.warning(this, "Campo obrigatório", ex.getMessage());
        }
    }

    private CartaDTO resultado;
    boolean isSalvo() { return salvo; }
    CartaDTO getCarta() { return resultado; }
}

package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import br.com.mtgmanager.bo.JogadorBO;
import br.com.mtgmanager.dao.impl.JogadorDAOImpl;
import br.com.mtgmanager.dto.JogadorDTO;

public class JogadoresPanel extends JPanel {
    private final JogadorBO bo = new JogadorBO(new JogadorDAOImpl());
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"ID", "Nome", "E-mail", "Cadastro"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final SearchField search = new SearchField("Buscar por nome ou e-mail...");
    private final JLabel count = new JLabel("0 jogadores");
    private final List<JogadorDTO> jogadores = new ArrayList<>();
    private final Runnable onChanged;
    private final AtomicLong reloadSequence = new AtomicLong();
    private final Timer searchTimer;

    public JogadoresPanel(Runnable onChanged) {
        this.onChanged = onChanged == null ? () -> { } : onChanged;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        searchTimer = new Timer(250, e -> filtrar());
        searchTimer.setRepeats(false);
        add(cabecalho(), BorderLayout.NORTH);
        add(conteudo(), BorderLayout.CENTER);
    }

    private JPanel cabecalho() {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Jogadores"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(21, Font.BOLD));
        JLabel subtitle = new JLabel("Cadastre e acompanhe os participantes da sua comunidade."); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        panel.add(title); panel.add(Box.createVerticalStrut(5)); panel.add(subtitle); return panel;
    }

    private JPanel conteudo() {
        JPanel root = new JPanel(new BorderLayout(0, 12)); root.setOpaque(false);
        JPanel tools = new JPanel(new BorderLayout(10, 0)); tools.setOpaque(false);
        search.setPreferredSize(new Dimension(360, 42)); tools.add(search, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        ActionButton edit = new ActionButton("Editar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton delete = new ActionButton("Excluir", new Color(92, 43, 59), new Color(132, 52, 74), Color.WHITE);
        ActionButton add = new ActionButton("＋ Novo jogador", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        edit.setEnabled(false); delete.setEnabled(false);
        actions.add(edit); actions.add(delete); actions.add(add); tools.add(actions, BorderLayout.EAST);

        table.setRowSorter(sorter); table.setFillsViewportHeight(true); table.setRowHeight(44);
        table.setShowVerticalLines(false); table.setShowHorizontalLines(true); table.setGridColor(Theme.BORDER);
        table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT); table.setFont(Theme.font(12, Font.PLAIN));
        table.getTableHeader().setBackground(Theme.SIDEBAR); table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setFont(Theme.font(10, Font.BOLD)); table.getTableHeader().setPreferredSize(new Dimension(10, 38));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(65); table.getColumnModel().getColumn(3).setPreferredWidth(160);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 18, Theme.BORDER); card.setLayout(new BorderLayout()); card.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9)); card.add(scroll);
        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false); count.setForeground(Theme.MUTED); count.setFont(Theme.font(10, Font.PLAIN)); footer.add(count, BorderLayout.WEST);
        root.add(tools, BorderLayout.NORTH); root.add(card, BorderLayout.CENTER); root.add(footer, BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void changedUpdate(DocumentEvent e) { searchTimer.restart(); }
        });
        table.getSelectionModel().addListSelectionListener(e -> { boolean selected = table.getSelectedRow() >= 0; edit.setEnabled(selected); delete.setEnabled(selected); });
        table.addMouseListener(new java.awt.event.MouseAdapter() { @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) editar(); } });
        add.addActionListener(e -> abrirFormulario(null)); edit.addActionListener(e -> editar()); delete.addActionListener(e -> excluir());
        return root;
    }

    public void recarregar() {
        long request = reloadSequence.incrementAndGet();
        count.setText("Carregando jogadores...");
        UiTasks.run(this, () -> bo.listar(""), result -> {
            if (request != reloadSequence.get()) return;
            jogadores.clear(); jogadores.addAll(result); preencherTabela();
        }, ex -> { if (request == reloadSequence.get()) Theme.error(this, "Falha ao carregar jogadores", ex.getMessage()); });
    }

    private void preencherTabela() {
        model.setRowCount(0);
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        for (JogadorDTO jogador : jogadores) {
            model.addRow(new Object[] {jogador.getId(), jogador.getNome(), jogador.getEmail(),
                    jogador.getDataCadastro() == null ? "—" : jogador.getDataCadastro().format(formatter)});
        }
        filtrar();
    }

    private void filtrar() {
        String value = search.getText().trim();
        sorter.setRowFilter(value.isEmpty() ? null : javax.swing.RowFilter.regexFilter("(?i)" + Pattern.quote(value)));
        count.setText(table.getRowCount() + " de " + model.getRowCount() + " jogadores");
    }

    private JogadorDTO selecionado() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).longValue();
        return jogadores.stream().filter(j -> j.getId() == id).findFirst().orElse(null);
    }

    private void editar() { JogadorDTO jogador = selecionado(); if (jogador != null) abrirFormulario(jogador); }

    private void abrirFormulario(JogadorDTO original) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                original == null ? "Novo jogador" : "Editar jogador", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true); dialog.setSize(560, 430); dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Theme.SURFACE); dialog.setLayout(new BorderLayout());
        JPanel root = new JPanel(); root.setOpaque(false); root.setBorder(BorderFactory.createEmptyBorder(25, 28, 15, 28));
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(original == null ? "Adicionar jogador" : "Editar cadastro");
        title.setFont(Theme.font(20, Font.BOLD)); title.setForeground(Theme.TEXT);
        JLabel subtitle = new JLabel("Informe os dados do participante."); subtitle.setFont(Theme.font(11, Font.PLAIN)); subtitle.setForeground(Theme.MUTED);
        root.add(title); root.add(Box.createVerticalStrut(6)); root.add(subtitle); root.add(Box.createVerticalStrut(23));
        JTextField name = campo(original == null ? "" : original.getNome());
        JTextField email = campo(original == null ? "" : original.getEmail());
        root.add(rotulo("NOME COMPLETO *")); root.add(name); root.add(Box.createVerticalStrut(17));
        root.add(rotulo("E-MAIL *")); root.add(email); root.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 0)); actions.setOpaque(false); actions.setBorder(BorderFactory.createEmptyBorder(12, 20, 20, 20));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton save = new ActionButton("Salvar jogador", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            JogadorDTO data = original == null ? new JogadorDTO() : original;
            data.setNome(name.getText()); data.setEmail(email.getText());
            save.setEnabled(false); save.setText("Salvando...");
            UiTasks.run(dialog, () -> { bo.salvar(data); return Boolean.TRUE; }, ignored -> {
                dialog.dispose(); recarregar(); onChanged.run();
                Theme.success(this, "Jogador salvo", "Cadastro salvo com sucesso.");
            }, ex -> { save.setEnabled(true); save.setText("Salvar jogador"); Theme.warning(dialog, "Não foi possível salvar", ex.getMessage()); });
        });
        actions.add(cancel); actions.add(save); dialog.add(root, BorderLayout.CENTER); dialog.add(actions, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true);
    }

    private JLabel rotulo(String text) {
        JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); label.setFont(Theme.font(9, Font.BOLD));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0)); return label;
    }

    private JTextField campo(String value) {
        JTextField field = new JTextField(value); field.setFont(Theme.font(12, Font.PLAIN)); field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT); field.setBackground(Theme.SURFACE_2);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        field.setPreferredSize(new Dimension(470, 42)); field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); return field;
    }

    private void excluir() {
        JogadorDTO jogador = selecionado(); if (jogador == null) return;
        if (!Theme.confirm(this, "Excluir jogador", "Deseja excluir " + jogador.getNome() + "?",
                "Jogadores vinculados a decks ou inscrições não poderão ser excluídos.", "Excluir", "Cancelar")) return;
        UiTasks.run(this, () -> { bo.excluir(jogador.getId()); return Boolean.TRUE; }, ignored -> {
            recarregar(); onChanged.run(); Theme.success(this, "Jogador excluído", "O cadastro foi removido.");
        }, ex -> Theme.error(this, "Não foi possível excluir", ex.getMessage()));
    }
}

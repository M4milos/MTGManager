package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import br.com.mtgmanager.bo.TorneioBO;
import br.com.mtgmanager.dao.impl.TorneioDAOImpl;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.InscricaoDTO;
import br.com.mtgmanager.dto.JogadorDTO;
import br.com.mtgmanager.dto.TorneioDTO;
import br.com.mtgmanager.dto.PartidaDTO;
import br.com.mtgmanager.dto.PartidaParticipanteDTO;

public class TorneiosPanel extends JPanel {
    private final TorneioBO bo = new TorneioBO(new TorneioDAOImpl());
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Torneio", "Formato", "Início", "Fim", "Inscritos", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final List<TorneioDTO> torneios = new ArrayList<>();
    private final AtomicLong reloadSequence = new AtomicLong();
    private final JLabel count = new JLabel("Carregando torneios...");

    public TorneiosPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        add(header(), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
    }

    private JPanel header() {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Torneios"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(21, Font.BOLD));
        JLabel subtitle = new JLabel("Organize eventos, inscreva jogadores com decks aprovados e acompanhe o andamento.");
        subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        panel.add(title); panel.add(Box.createVerticalStrut(5)); panel.add(subtitle); return panel;
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout(0, 12)); root.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false);
        ActionButton registrations = new ActionButton("Inscrições", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton rounds = new ActionButton("Rodadas / partidas", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton generate = new ActionButton("Gerar rodada", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton start = new ActionButton("Iniciar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton finish = new ActionButton("Encerrar", new Color(92, 43, 59), new Color(132, 52, 74), Color.WHITE);
        ActionButton add = new ActionButton("＋ Novo torneio", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        registrations.setEnabled(false); rounds.setEnabled(false); generate.setEnabled(false); start.setEnabled(false); finish.setEnabled(false);
        actions.add(registrations); actions.add(rounds); actions.add(generate); actions.add(start); actions.add(finish); actions.add(add);

        table.setRowHeight(44); table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT); table.setFont(Theme.font(11, Font.PLAIN));
        table.setGridColor(Theme.BORDER); table.setShowVerticalLines(false); table.getTableHeader().setBackground(Theme.SIDEBAR);
        table.getTableHeader().setForeground(Theme.MUTED); table.getTableHeader().setFont(Theme.font(10, Font.BOLD));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 16, Theme.BORDER); card.setLayout(new BorderLayout()); card.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9)); card.add(scroll);
        JPanel footer = new JPanel(new BorderLayout()); footer.setOpaque(false);
        count.setForeground(Theme.MUTED); count.setFont(Theme.font(10, Font.PLAIN));
        JLabel hint = new JLabel("Inscrições aceitam apenas decks do formato do torneio com validação aprovada.");
        hint.setForeground(Theme.MUTED); hint.setFont(Theme.font(10, Font.PLAIN));
        footer.add(count, BorderLayout.WEST); footer.add(hint, BorderLayout.EAST);
        root.add(actions, BorderLayout.NORTH); root.add(card, BorderLayout.CENTER); root.add(footer, BorderLayout.SOUTH);

        table.getSelectionModel().addListSelectionListener(e -> {
            TorneioDTO tournament = selecionado();
            boolean selected = tournament != null;
            registrations.setEnabled(selected); rounds.setEnabled(selected);
            generate.setEnabled(selected && "EM_ANDAMENTO".equals(tournament.getStatus()));
            start.setEnabled(selected && "PLANEJADO".equals(tournament.getStatus()));
            finish.setEnabled(selected && "EM_ANDAMENTO".equals(tournament.getStatus()));
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) inscricoes(); }
        });
        add.addActionListener(e -> novo());
        registrations.addActionListener(e -> inscricoes());
        rounds.addActionListener(e -> rodadas());
        generate.addActionListener(e -> gerarRodada());
        start.addActionListener(e -> alterarStatus("EM_ANDAMENTO"));
        finish.addActionListener(e -> alterarStatus("ENCERRADO"));
        return root;
    }

    public void recarregar() {
        long request = reloadSequence.incrementAndGet();
        count.setText("Carregando torneios...");
        UiTasks.run(this, () -> bo.listar(), result -> {
            if (request != reloadSequence.get()) return;
            torneios.clear(); torneios.addAll(result);
            model.setRowCount(0);
            for (TorneioDTO tournament : torneios) {
                model.addRow(new Object[] {tournament.getId(), tournament.getNome(), tournament.getFormatoNome(),
                        tournament.getDataInicio(), tournament.getDataFim() == null ? "—" : tournament.getDataFim(),
                        tournament.getInscritos(), rotuloStatus(tournament.getStatus())});
            }
            count.setText(torneios.size() + " torneio(s) cadastrado(s)");
        }, ex -> { if (request == reloadSequence.get()) Theme.error(this, "Falha ao carregar torneios", ex.getMessage()); });
    }

    private String rotuloStatus(String status) {
        if (status == null) return "—";
        return switch (status) {
            case "PLANEJADO" -> "Planejado";
            case "EM_ANDAMENTO" -> "Em andamento";
            case "ENCERRADO" -> "Encerrado";
            case "CANCELADO" -> "Cancelado";
            default -> status;
        };
    }

    private TorneioDTO selecionado() {
        int row = table.getSelectedRow(); if (row < 0) return null;
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).longValue();
        return torneios.stream().filter(t -> t.getId() == id).findFirst().orElse(null);
    }

    private void novo() {
        UiTasks.run(this, () -> bo.listarFormatos(), formatos -> {
            if (formatos.isEmpty()) { Theme.warning(this, "Nenhum formato", "Cadastre um formato antes de criar torneios."); return; }
            mostrarFormularioTorneio(formatos);
        }, ex -> Theme.error(this, "Falha ao abrir formulário", ex.getMessage()));
    }

    private void mostrarFormularioTorneio(List<FormatoDTO> formatos) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Novo torneio", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true); dialog.setSize(610, 570); dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Theme.BG); dialog.setLayout(new BorderLayout());
        JPanel body = new JPanel(); body.setOpaque(false); body.setBorder(BorderFactory.createEmptyBorder(25, 28, 12, 28)); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Criar torneio"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(20, Font.BOLD));
        JLabel subtitle = new JLabel("Defina o formato e o período do evento."); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        body.add(title); body.add(Box.createVerticalStrut(5)); body.add(subtitle); body.add(Box.createVerticalStrut(23));
        JTextField name = campo("");
        JComboBox<FormatoDTO> format = new JComboBox<>(formatos.toArray(new FormatoDTO[0])); Theme.styleCombo(format);
        JTextField startDate = campo(LocalDate.now().toString()); JTextField endDate = campo("");
        body.add(rotulo("NOME DO TORNEIO *")); body.add(name); body.add(Box.createVerticalStrut(16));
        body.add(rotulo("FORMATO *")); body.add(format); body.add(Box.createVerticalStrut(16));
        body.add(rotulo("DATA DE INÍCIO * (AAAA-MM-DD)")); body.add(startDate); body.add(Box.createVerticalStrut(16));
        body.add(rotulo("DATA DE FIM (OPCIONAL)")); body.add(endDate); body.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false); actions.setBorder(BorderFactory.createEmptyBorder(12, 22, 21, 22));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton save = new ActionButton("Criar torneio", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            try {
                if (format.getSelectedItem() == null) throw new IllegalArgumentException("Selecione o formato.");
                TorneioDTO tournament = new TorneioDTO(); tournament.setNome(name.getText());
                tournament.setFormatoId(((FormatoDTO) format.getSelectedItem()).getId());
                tournament.setDataInicio(LocalDate.parse(startDate.getText().trim()));
                tournament.setDataFim(endDate.getText().isBlank() ? null : LocalDate.parse(endDate.getText().trim()));
                save.setEnabled(false); save.setText("Criando...");
                UiTasks.run(dialog, () -> { bo.salvar(tournament); return Boolean.TRUE; }, ignored -> {
                    dialog.dispose(); recarregar(); Theme.success(this, "Torneio criado", "O torneio foi cadastrado.");
                }, ex -> { save.setEnabled(true); save.setText("Criar torneio"); Theme.warning(dialog, "Não foi possível criar", ex.getMessage()); });
            } catch (Exception ex) { Theme.warning(dialog, "Dados inválidos", ex.getMessage()); }
        });
        actions.add(cancel); actions.add(save); dialog.add(body, BorderLayout.CENTER); dialog.add(actions, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true);
    }

    private void alterarStatus(String status) {
        TorneioDTO tournament = selecionado(); if (tournament == null) return;
        String action = "ENCERRADO".equals(status) ? "encerrar" : "iniciar";
        if (!Theme.confirm(this, "Confirmar ação", "Deseja " + action + " o torneio " + tournament.getNome() + "?", null, "Confirmar", "Cancelar")) return;
        UiTasks.run(this, () -> { bo.alterarStatus(tournament.getId(), status); return Boolean.TRUE; }, ignored -> {
            recarregar(); Theme.success(this, "Status atualizado", "O torneio foi atualizado.");
        }, ex -> Theme.error(this, "Falha ao atualizar torneio", ex.getMessage()));
    }

    private void inscricoes() {
        TorneioDTO tournament = selecionado(); if (tournament == null) return;
        new InscricoesDialog(SwingUtilities.getWindowAncestor(this), tournament, bo, this::recarregar).setVisible(true);
    }

    private void gerarRodada() {
        TorneioDTO tournament = selecionado(); if (tournament == null) return;
        if (!Theme.confirm(this, "Gerar rodada", "Deseja gerar a próxima rodada do torneio " + tournament.getNome() + "?",
                "Os jogadores confirmados serão distribuídos em mesas de até quatro participantes.", "Gerar rodada", "Cancelar")) return;
        UiTasks.run(this, () -> bo.gerarRodada(tournament.getId()), number -> {
            recarregar(); Theme.success(this, "Rodada criada", "Rodada " + number + " criada com as inscrições confirmadas.");
            new PartidasDialog(SwingUtilities.getWindowAncestor(this), tournament, bo).setVisible(true);
        }, ex -> Theme.warning(this, "Não foi possível gerar a rodada", ex.getMessage()));
    }

    private void rodadas() {
        TorneioDTO tournament = selecionado(); if (tournament == null) return;
        new PartidasDialog(SwingUtilities.getWindowAncestor(this), tournament, bo).setVisible(true);
    }

    private JLabel rotulo(String text) {
        JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); label.setFont(Theme.font(9, Font.BOLD));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0)); return label;
    }

    private JTextField campo(String value) {
        JTextField field = new JTextField(value); field.setFont(Theme.font(12, Font.PLAIN)); field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT); field.setBackground(Theme.SURFACE_2);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER), BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        field.setPreferredSize(new Dimension(500, 42)); field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42)); return field;
    }
}

class InscricoesDialog extends JDialog {
    private final TorneioDTO torneio;
    private final TorneioBO bo;
    private final Runnable changed;
    private final List<InscricaoDTO> inscricoes = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"Jogador", "Deck", "Status"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel count = new JLabel("Carregando inscrições...");
    private final AtomicLong reloadSequence = new AtomicLong();

    InscricoesDialog(java.awt.Window owner, TorneioDTO torneio, TorneioBO bo, Runnable changed) {
        super(owner, "Inscrições — " + torneio.getNome(), ModalityType.APPLICATION_MODAL);
        this.torneio = torneio; this.bo = bo; this.changed = changed;
        setUndecorated(true); setSize(790, 560); setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG); setLayout(new BorderLayout(0, 10));
        add(header(), BorderLayout.NORTH); add(content(), BorderLayout.CENTER); add(footer(), BorderLayout.SOUTH);
        recarregar();
    }

    private JPanel header() {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(19, 22, 0, 22));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Inscrições"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(18, Font.BOLD));
        JLabel subtitle = new JLabel(torneio.getNome() + " • " + torneio.getFormatoNome()); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(10, Font.PLAIN));
        panel.add(title); panel.add(Box.createVerticalStrut(4)); panel.add(subtitle); return panel;
    }

    private JPanel content() {
        JPanel panel = new JPanel(new BorderLayout(0, 8)); panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 22));
        table.setRowHeight(40); table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT); table.setFont(Theme.font(11, Font.PLAIN)); table.setGridColor(Theme.BORDER);
        table.getTableHeader().setBackground(Theme.SIDEBAR); table.getTableHeader().setForeground(Theme.MUTED); table.getTableHeader().setFont(Theme.font(9, Font.BOLD));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 15, Theme.BORDER); card.setLayout(new BorderLayout()); card.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8)); card.add(scroll);
        count.setForeground(Theme.MUTED); count.setFont(Theme.font(10, Font.PLAIN));
        panel.add(count, BorderLayout.NORTH); panel.add(card, BorderLayout.CENTER); return panel;
    }

    private JPanel footer() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12)); panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(0, 18, 8, 18));
        ActionButton cancel = new ActionButton("Cancelar inscrição", new Color(92, 43, 59), new Color(132, 52, 74), Color.WHITE);
        ActionButton add = new ActionButton("＋ Inscrever jogador", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        ActionButton close = new ActionButton("Fechar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        cancel.addActionListener(e -> cancelar()); add.addActionListener(e -> inscrever()); close.addActionListener(e -> dispose());
        panel.add(cancel); panel.add(add); panel.add(close); return panel;
    }

    private void recarregar() {
        long request = reloadSequence.incrementAndGet(); count.setText("Atualizando inscrições...");
        UiTasks.run(this, () -> bo.listarInscricoes(torneio.getId()), result -> {
            if (request != reloadSequence.get()) return;
            inscricoes.clear(); inscricoes.addAll(result); model.setRowCount(0);
            for (InscricaoDTO item : inscricoes) model.addRow(new Object[] {item.getJogadorNome(), item.getDeckNome(), item.getStatus()});
            count.setText(inscricoes.size() + " inscrição(ões)");
        }, ex -> { if (request == reloadSequence.get()) Theme.error(this, "Falha ao carregar inscrições", ex.getMessage()); });
    }

    private void inscrever() {
        UiTasks.run(this, () -> bo.listarJogadores(), jogadores -> {
            if (jogadores.isEmpty()) { Theme.warning(this, "Sem jogadores", "Cadastre jogadores antes de inscrevê-los."); return; }
            mostrarFormularioInscricao(jogadores);
        }, ex -> Theme.error(this, "Falha ao carregar jogadores", ex.getMessage()));
    }

    private void mostrarFormularioInscricao(List<JogadorDTO> jogadores) {
        JDialog dialog = new JDialog(this, "Inscrever jogador", ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true); dialog.setSize(600, 420); dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Theme.BG); dialog.setLayout(new BorderLayout());
        JPanel body = new JPanel(); body.setOpaque(false); body.setBorder(BorderFactory.createEmptyBorder(24, 26, 12, 26)); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Nova inscrição"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(19, Font.BOLD));
        JLabel subtitle = new JLabel("Selecione um jogador e um deck aprovado no formato do torneio."); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(10, Font.PLAIN));
        body.add(title); body.add(Box.createVerticalStrut(5)); body.add(subtitle); body.add(Box.createVerticalStrut(22));
        JComboBox<JogadorDTO> player = new JComboBox<>(jogadores.toArray(new JogadorDTO[0])); Theme.styleCombo(player);
        JComboBox<DeckDTO> deck = new JComboBox<>(); Theme.styleCombo(deck); deck.setEnabled(false);
        JLabel deckStatus = new JLabel("Selecione um jogador para buscar os decks aprovados."); deckStatus.setForeground(Theme.MUTED); deckStatus.setFont(Theme.font(9, Font.PLAIN));
        body.add(rotulo("JOGADOR")); body.add(player); body.add(Box.createVerticalStrut(18));
        body.add(rotulo("DECK APROVADO PARA " + torneio.getFormatoNome().toUpperCase())); body.add(deck); body.add(Box.createVerticalStrut(6)); body.add(deckStatus); body.add(Box.createVerticalGlue());
        AtomicLong deckRequest = new AtomicLong();
        Runnable loadDecks = () -> {
            JogadorDTO selectedPlayer = (JogadorDTO) player.getSelectedItem();
            if (selectedPlayer == null) return;
            long request = deckRequest.incrementAndGet(); deckStatus.setText("Buscando decks aprovados..."); deck.setEnabled(false); deck.removeAllItems();
            UiTasks.run(dialog, () -> bo.listarDecksAprovados(selectedPlayer.getId(), torneio.getFormatoId()), decks -> {
                if (request != deckRequest.get()) return;
                deck.removeAllItems(); for (DeckDTO item : decks) deck.addItem(item);
                deck.setEnabled(!decks.isEmpty());
                deckStatus.setText(decks.isEmpty() ? "Este jogador ainda não possui deck aprovado neste formato." : decks.size() + " deck(s) disponível(is).");
            }, ex -> deckStatus.setText("Falha ao buscar decks: " + ex.getMessage()));
        };
        player.addActionListener(e -> loadDecks.run());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false); actions.setBorder(BorderFactory.createEmptyBorder(12, 20, 20, 20));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton save = new ActionButton("Confirmar inscrição", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            JogadorDTO selectedPlayer = (JogadorDTO) player.getSelectedItem(); DeckDTO selectedDeck = (DeckDTO) deck.getSelectedItem();
            if (selectedPlayer == null || selectedDeck == null) { Theme.warning(dialog, "Dados incompletos", "Selecione um jogador e um deck aprovado."); return; }
            save.setEnabled(false); save.setText("Inscrevendo...");
            UiTasks.run(dialog, () -> { bo.inscrever(torneio.getId(), selectedPlayer.getId(), selectedDeck.getId()); return Boolean.TRUE; }, ignored -> {
                dialog.dispose(); recarregar(); changed.run(); Theme.success(this, "Inscrição confirmada", "Jogador inscrito com deck validado.");
            }, ex -> { save.setEnabled(true); save.setText("Confirmar inscrição"); Theme.warning(dialog, "Não foi possível inscrever", ex.getMessage()); });
        });
        actions.add(cancel); actions.add(save); dialog.add(body, BorderLayout.CENTER); dialog.add(actions, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save); loadDecks.run(); dialog.setVisible(true);
    }

    private void cancelar() {
        int row = table.getSelectedRow(); if (row < 0) { Theme.warning(this, "Selecione uma inscrição", "Selecione uma linha para cancelar."); return; }
        int modelRow = table.convertRowIndexToModel(row);
        if (modelRow < 0 || modelRow >= inscricoes.size()) return;
        InscricaoDTO selected = inscricoes.get(modelRow);
        if (!Theme.confirm(this, "Cancelar inscrição", "Cancelar a inscrição de " + selected.getJogadorNome() + "?", null, "Cancelar inscrição", "Voltar")) return;
        UiTasks.run(this, () -> { bo.cancelarInscricao(torneio.getId(), selected.getJogadorId()); return Boolean.TRUE; }, ignored -> {
            recarregar(); changed.run(); Theme.success(this, "Inscrição cancelada", "A inscrição foi removida.");
        }, ex -> Theme.error(this, "Falha ao cancelar", ex.getMessage()));
    }

    private JLabel rotulo(String text) {
        JLabel label = new JLabel(text); label.setForeground(Theme.MUTED); label.setFont(Theme.font(9, Font.BOLD));
        label.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0)); return label;
    }
}

class PartidasDialog extends JDialog {
    private final TorneioDTO torneio;
    private final TorneioBO bo;
    private final List<PartidaDTO> partidas = new ArrayList<>();
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"ID", "Rodada", "Mesa", "Participantes", "Vencedor"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final JLabel status = new JLabel("Carregando partidas...");
    private final AtomicLong reloadSequence = new AtomicLong();

    PartidasDialog(java.awt.Window owner, TorneioDTO torneio, TorneioBO bo) {
        super(owner, "Rodadas e partidas — " + torneio.getNome(), ModalityType.APPLICATION_MODAL);
        this.torneio = torneio; this.bo = bo;
        setUndecorated(true); setSize(940, 620); setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG); setLayout(new BorderLayout(10, 10));
        add(header(), BorderLayout.NORTH); add(content(), BorderLayout.CENTER); add(footer(), BorderLayout.SOUTH);
        recarregar();
    }

    private JPanel header() {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 0, 22));
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Rodadas e partidas"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(18, Font.BOLD));
        JLabel subtitle = new JLabel(torneio.getNome() + " • " + torneio.getFormatoNome()); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        panel.add(title); panel.add(Box.createVerticalStrut(4)); panel.add(subtitle); return panel;
    }

    private JPanel content() {
        JPanel panel = new JPanel(new BorderLayout(0, 8)); panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 22));
        status.setForeground(Theme.MUTED); status.setFont(Theme.font(10, Font.PLAIN));
        table.setRowHeight(40); table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT); table.setFont(Theme.font(11, Font.PLAIN)); table.setGridColor(Theme.BORDER);
        table.getTableHeader().setBackground(Theme.SIDEBAR); table.getTableHeader().setForeground(Theme.MUTED); table.getTableHeader().setFont(Theme.font(9, Font.BOLD));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(55);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 15, Theme.BORDER); card.setLayout(new BorderLayout()); card.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8)); card.add(scroll);
        panel.add(status, BorderLayout.NORTH); panel.add(card, BorderLayout.CENTER); return panel;
    }

    private JPanel footer() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 14)); panel.setOpaque(false);
        ActionButton refresh = new ActionButton("Atualizar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton winner = new ActionButton("Registrar vencedor", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        ActionButton close = new ActionButton("Fechar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        refresh.addActionListener(e -> recarregar()); winner.addActionListener(e -> registrarVencedor()); close.addActionListener(e -> dispose());
        panel.add(refresh); panel.add(winner); panel.add(close); return panel;
    }

    private void recarregar() {
        long request = reloadSequence.incrementAndGet(); status.setText("Atualizando partidas...");
        UiTasks.run(this, () -> bo.listarPartidas(torneio.getId()), result -> {
            if (request != reloadSequence.get()) return;
            partidas.clear(); partidas.addAll(result); model.setRowCount(0);
            for (PartidaDTO partida : partidas) model.addRow(new Object[] {partida.getId(), partida.getRodada(), partida.getMesa(), partida.getNomesParticipantes(), partida.getVencedor()});
            status.setText(partidas.size() + " mesa(s) registrada(s)");
        }, ex -> { if (request == reloadSequence.get()) Theme.error(this, "Falha ao carregar partidas", ex.getMessage()); });
    }

    private PartidaDTO selecionada() {
        int row = table.getSelectedRow(); if (row < 0) return null;
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).longValue();
        return partidas.stream().filter(p -> p.getId() == id).findFirst().orElse(null);
    }

    private void registrarVencedor() {
        PartidaDTO partida = selecionada();
        if (partida == null) { Theme.warning(this, "Selecione uma partida", "Escolha uma mesa para registrar o resultado."); return; }
        if (partida.getParticipantes().isEmpty()) return;
        JDialog dialog = new JDialog(this, "Registrar resultado", ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true); dialog.setSize(540, 360); dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Theme.BG); dialog.setLayout(new BorderLayout());
        JPanel body = new JPanel(); body.setOpaque(false); body.setBorder(BorderFactory.createEmptyBorder(24, 26, 12, 26)); body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Definir vencedor"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(19, Font.BOLD));
        JLabel subtitle = new JLabel("Rodada " + partida.getRodada() + " • Mesa " + partida.getMesa()); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(10, Font.PLAIN));
        JComboBox<PartidaParticipanteDTO> winner = new JComboBox<>(partida.getParticipantes().toArray(new PartidaParticipanteDTO[0]));
        Theme.styleCombo(winner); winner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        body.add(title); body.add(Box.createVerticalStrut(5)); body.add(subtitle); body.add(Box.createVerticalStrut(24));
        JLabel label = new JLabel("JOGADOR VENCEDOR"); label.setForeground(Theme.MUTED); label.setFont(Theme.font(9, Font.BOLD));
        body.add(label); body.add(Box.createVerticalStrut(7)); body.add(winner); body.add(Box.createVerticalGlue());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); actions.setOpaque(false); actions.setBorder(BorderFactory.createEmptyBorder(12, 20, 20, 20));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton save = new ActionButton("Salvar resultado", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            PartidaParticipanteDTO selected = (PartidaParticipanteDTO) winner.getSelectedItem();
            if (selected == null) { Theme.warning(dialog, "Selecione o vencedor", "Escolha um participante."); return; }
            save.setEnabled(false); save.setText("Salvando...");
            UiTasks.run(dialog, () -> { bo.registrarVencedor(partida.getId(), selected.getInscricaoId()); return Boolean.TRUE; }, ignored -> {
                dialog.dispose(); recarregar();
                Theme.success(this, "Resultado registrado", "Vitória registrada para " + selected.getJogadorNome() + ". Pontuação: 3 pontos para o vencedor e 1 para os demais participantes.");
            }, ex -> { save.setEnabled(true); save.setText("Salvar resultado"); Theme.error(dialog, "Falha ao registrar resultado", ex.getMessage()); });
        });
        actions.add(cancel); actions.add(save); dialog.add(body, BorderLayout.CENTER); dialog.add(actions, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save); dialog.setVisible(true);
    }
}

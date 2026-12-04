package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import br.com.mtgmanager.bo.DeckBO;
import br.com.mtgmanager.bo.ValidacaoDeckBO;
import br.com.mtgmanager.dao.impl.DeckDAOImpl;
import br.com.mtgmanager.dao.impl.ValidacaoDeckDAOImpl;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.ErroValidacaoDTO;
import br.com.mtgmanager.dto.ValidacaoResultadoDTO;

public class ValidacaoPanel extends JPanel {
    private final DeckBO deckBO = new DeckBO(new DeckDAOImpl());
    private final ValidacaoDeckBO validacaoBO = new ValidacaoDeckBO(new ValidacaoDeckDAOImpl());
    private final JComboBox<DeckDTO> deckCombo = new JComboBox<>();
    private final JLabel resultTitle = new JLabel("Selecione um deck para validar");
    private final JLabel resultDetail = new JLabel("As regras serão verificadas usando os dados do formato e do Scryfall.");
    private final JLabel status = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"Regra", "Carta", "Descrição"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final AtomicLong loadSequence = new AtomicLong();

    public ValidacaoPanel() {
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        add(header(), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
        Theme.styleCombo(deckCombo);
    }

    private JPanel header() {
        JPanel panel = new JPanel(); panel.setOpaque(false); panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Validação de decks"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(21, Font.BOLD));
        JLabel subtitle = new JLabel("Verifique tamanho, limite de cópias, identidade de cores e legalidade do formato.");
        subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        panel.add(title); panel.add(Box.createVerticalStrut(5)); panel.add(subtitle); return panel;
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout(0, 14)); root.setOpaque(false);
        RoundedPanel control = new RoundedPanel(Theme.SURFACE, 16, Theme.BORDER);
        control.setLayout(new BorderLayout(12, 0)); control.setBorder(BorderFactory.createEmptyBorder(15, 17, 15, 17));
        JPanel left = new JPanel(); left.setOpaque(false); left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        JLabel label = new JLabel("DECK PARA VALIDAR"); label.setForeground(Theme.MUTED); label.setFont(Theme.font(9, Font.BOLD));
        deckCombo.setPreferredSize(new Dimension(470, 42)); deckCombo.setMaximumSize(new Dimension(600, 42));
        left.add(label); left.add(Box.createVerticalStrut(7)); left.add(deckCombo);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 8)); actions.setOpaque(false);
        ActionButton refresh = new ActionButton("Atualizar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton validate = new ActionButton("Validar deck", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        actions.add(refresh); actions.add(validate);
        control.add(left, BorderLayout.CENTER); control.add(actions, BorderLayout.EAST);

        RoundedPanel result = new RoundedPanel(Theme.SURFACE, 16, Theme.BORDER);
        result.setLayout(new BorderLayout(0, 10)); result.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JPanel summary = new JPanel(); summary.setOpaque(false); summary.setLayout(new BoxLayout(summary, BoxLayout.Y_AXIS));
        resultTitle.setForeground(Theme.TEXT); resultTitle.setFont(Theme.font(16, Font.BOLD));
        resultDetail.setForeground(Theme.MUTED); resultDetail.setFont(Theme.font(11, Font.PLAIN));
        status.setForeground(Theme.MUTED); status.setFont(Theme.font(10, Font.PLAIN));
        summary.add(resultTitle); summary.add(Box.createVerticalStrut(5)); summary.add(resultDetail); summary.add(Box.createVerticalStrut(5)); summary.add(status);
        result.add(summary, BorderLayout.NORTH);
        table.setRowHeight(40); table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT); table.setFont(Theme.font(11, Font.PLAIN));
        table.setGridColor(Theme.BORDER); table.setShowVerticalLines(false); table.getTableHeader().setBackground(Theme.SIDEBAR);
        table.getTableHeader().setForeground(Theme.MUTED); table.getTableHeader().setFont(Theme.font(10, Font.BOLD));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        result.add(scroll, BorderLayout.CENTER);
        root.add(control, BorderLayout.NORTH); root.add(result, BorderLayout.CENTER);
        refresh.addActionListener(e -> recarregar()); validate.addActionListener(e -> validar());
        return root;
    }

    public void recarregar() {
        long selectedId = deckCombo.getSelectedItem() instanceof DeckDTO d ? d.getId() : -1;
        long request = loadSequence.incrementAndGet();
        status.setText("Carregando decks...");
        UiTasks.run(this, () -> deckBO.listar(), decks -> {
            if (request != loadSequence.get()) return;
            deckCombo.removeAllItems();
            for (DeckDTO deck : decks) deckCombo.addItem(deck);
            if (selectedId > 0) {
                for (int i = 0; i < deckCombo.getItemCount(); i++) {
                    if (deckCombo.getItemAt(i).getId() == selectedId) { deckCombo.setSelectedIndex(i); break; }
                }
            }
            if (deckCombo.getItemCount() == 0) {
                resultTitle.setText("Nenhum deck cadastrado");
                resultDetail.setText("Cadastre um deck antes de executar a validação.");
                status.setText(" ");
            } else {
                status.setText(decks.size() + " deck(s) disponíveis para validação.");
            }
        }, ex -> { if (request == loadSequence.get()) Theme.error(this, "Falha ao carregar decks", ex.getMessage()); });
    }

    private void validar() {
        DeckDTO deck = (DeckDTO) deckCombo.getSelectedItem();
        if (deck == null) { Theme.warning(this, "Selecione um deck", "Não há deck selecionado para validação."); return; }
        status.setText("Validando " + deck.getNome() + "...");
        UiTasks.run(this, () -> validacaoBO.validar(deck.getId()), resultado -> exibirResultado(resultado),
                ex -> { status.setText("Falha na validação."); Theme.error(this, "Falha na validação", ex.getMessage()); });
    }

    private void exibirResultado(ValidacaoResultadoDTO resultado) {
        model.setRowCount(0);
        for (ErroValidacaoDTO error : resultado.getErros()) {
            model.addRow(new Object[] {error.getRegra(), error.getCartaNome() == null ? "—" : error.getCartaNome(), error.getDescricao()});
        }
        resultTitle.setText(resultado.isAprovado() ? "✓ Deck aprovado" : "! Deck reprovado");
        resultTitle.setForeground(resultado.isAprovado() ? Theme.GREEN : new Color(235, 177, 75));
        resultDetail.setText(resultado.getResumo() + " Total de cartas: " + resultado.getTotalCartas() + ". Validação #" + resultado.getId() + ".");
        status.setText("Validação concluída e histórico salvo no banco.");
        if (resultado.isAprovado()) Theme.success(this, "Validação concluída", resultado.getResumo());
        else Theme.warning(this, "Foram encontrados problemas", resultado.getResumo() + " Consulte a lista de ocorrências abaixo.");
    }
}

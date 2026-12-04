package br.com.mtgmanager.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Window;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import javax.swing.JComboBox;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JFileChooser;
import javax.swing.JTextArea;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.DefaultListCellRenderer;
import java.awt.Component;

import br.com.mtgmanager.bo.DeckBO;
import br.com.mtgmanager.dao.impl.DeckDAOImpl;
import br.com.mtgmanager.dto.CartaOpcaoDTO;
import br.com.mtgmanager.dto.DeckCartaDTO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.JogadorDTO;

public class DecksPanel extends JPanel {
    private final DeckBO bo = new DeckBO(new DeckDAOImpl());
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[] {"ID", "Deck", "Jogador", "Formato", "Comandante", "Cartas", "Última validação"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final SearchField search = new SearchField("Buscar deck, jogador ou comandante...");
    private final JLabel count = new JLabel("0 decks");
    private final List<DeckDTO> decks = new ArrayList<>();
    private final Runnable onChanged;
    private final AtomicLong reloadSequence = new AtomicLong();
    private final Timer searchTimer;

    public DecksPanel(Runnable onChanged) {
        this.onChanged = onChanged == null ? () -> { } : onChanged;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        searchTimer = new Timer(300, e -> filtrar());
        searchTimer.setRepeats(false);
        add(header(), BorderLayout.NORTH);
        add(content(), BorderLayout.CENTER);
    }

    private JPanel header() {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Decks");
        title.setForeground(Theme.TEXT);
        title.setFont(Theme.font(21, Font.BOLD));
        JLabel subtitle = new JLabel("Organize listas, escolha comandantes e mantenha cada deck pronto para validação.");
        subtitle.setForeground(Theme.MUTED);
        subtitle.setFont(Theme.font(11, Font.PLAIN));
        panel.add(title);
        panel.add(Box.createVerticalStrut(5));
        panel.add(subtitle);
        return panel;
    }

    private JPanel content() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setOpaque(false);
        JPanel tools = new JPanel(new BorderLayout(10, 0));
        tools.setOpaque(false);
        search.setPreferredSize(new Dimension(360, 42));
        tools.add(search, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        ActionButton compose = new ActionButton("Composição", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton edit = new ActionButton("Editar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton archive = new ActionButton("Arquivar", new Color(92, 43, 59), new Color(132, 52, 74), Color.WHITE);
        ActionButton importList = new ActionButton("Importar lista", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton exportList = new ActionButton("Exportar lista", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton add = new ActionButton("＋ Novo deck", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        compose.setEnabled(false);
        edit.setEnabled(false);
        archive.setEnabled(false);
        importList.setEnabled(false);
        exportList.setEnabled(false);
        actions.add(compose);
        actions.add(importList);
        actions.add(exportList);
        actions.add(edit);
        actions.add(archive);
        actions.add(add);
        tools.add(actions, BorderLayout.EAST);

        styleTable();
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 18, Theme.BORDER);
        card.setLayout(new BorderLayout());
        card.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
        card.add(scroll);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        count.setForeground(Theme.MUTED);
        count.setFont(Theme.font(10, Font.PLAIN));
        footer.add(count, BorderLayout.WEST);
        root.add(tools, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void changedUpdate(DocumentEvent e) { searchTimer.restart(); }
        });
        table.getSelectionModel().addListSelectionListener(e -> {
            boolean selected = table.getSelectedRow() >= 0;
            compose.setEnabled(selected);
            edit.setEnabled(selected);
            archive.setEnabled(selected);
            importList.setEnabled(selected);
            exportList.setEnabled(selected);
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) composicao();
            }
        });
        add.addActionListener(e -> abrirFormulario(null));
        edit.addActionListener(e -> editar());
        archive.addActionListener(e -> arquivar());
        compose.addActionListener(e -> composicao());
        importList.addActionListener(e -> importarLista());
        exportList.addActionListener(e -> exportarLista());
        return root;
    }

    private void styleTable() {
        table.setRowSorter(sorter);
        table.setFillsViewportHeight(true);
        table.setRowHeight(44);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setBackground(Theme.SURFACE);
        table.setForeground(Theme.TEXT);
        table.setFont(Theme.font(12, Font.PLAIN));
        table.getTableHeader().setBackground(Theme.SIDEBAR);
        table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setFont(Theme.font(10, Font.BOLD));
        table.getTableHeader().setPreferredSize(new Dimension(10, 38));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(55);
    }

    public void recarregar() {
        long request = reloadSequence.incrementAndGet();
        count.setText("Carregando decks...");
        UiTasks.run(this, () -> bo.listar(), result -> {
            if (request != reloadSequence.get()) return;
            decks.clear();
            decks.addAll(result);
            preencherTabela();
        }, ex -> {
            if (request == reloadSequence.get()) Theme.error(this, "Falha ao carregar decks", ex.getMessage());
        });
    }

    private void preencherTabela() {
        model.setRowCount(0);
        for (DeckDTO deck : decks) {
            String validation = deck.getUltimaValidacaoAprovada() == null ? "Não validado"
                    : deck.getUltimaValidacaoAprovada() ? "Aprovado" : "Reprovado";
            int total = deck.getTotalCartas() + (deck.getComandanteId() != null ? 1 : 0);
            model.addRow(new Object[] {deck.getId(), deck.getNome(), deck.getJogadorNome(), deck.getFormatoNome(),
                    deck.getComandanteNome() == null ? "—" : deck.getComandanteNome(), total, validation});
        }
        filtrar();
    }

    private void filtrar() {
        String value = search.getText().trim();
        sorter.setRowFilter(value.isEmpty() ? null : javax.swing.RowFilter.regexFilter(
                "(?i)" + Pattern.quote(value)));
        count.setText(table.getRowCount() + " de " + model.getRowCount() + " decks");
    }

    private DeckDTO selecionado() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).longValue();
        return decks.stream().filter(deck -> deck.getId() == id).findFirst().orElse(null);
    }

    private void editar() {
        DeckDTO deck = selecionado();
        if (deck != null) abrirFormulario(deck);
    }

    private void abrirFormulario(DeckDTO original) {
        count.setText("Preparando formulário...");
        UiTasks.run(this, () -> {
            List<JogadorDTO> jogadores = bo.listarJogadores();
            List<FormatoDTO> formatos = bo.listarFormatos();
            CartaOpcaoDTO comandante = null;
            if (original != null && original.getComandanteId() != null && original.getComandanteNome() != null) {
                List<CartaOpcaoDTO> encontrados = bo.buscarCartas(original.getComandanteNome(), 30);
                for (CartaOpcaoDTO carta : encontrados) {
                    if (carta.getId() == original.getComandanteId()) { comandante = carta; break; }
                }
            }
            return new FormData(jogadores, formatos, comandante);
        }, data -> {
            if (data.jogadores.isEmpty() || data.formatos.isEmpty()) {
                Theme.warning(this, "Cadastros necessários", "Cadastre ao menos um jogador e um formato antes de criar um deck.");
                return;
            }
            mostrarFormulario(original, data);
            count.setText(decks.size() + " decks cadastrados");
        }, ex -> Theme.error(this, "Falha ao preparar formulário", ex.getMessage()));
    }

    private static class FormData {
        final List<JogadorDTO> jogadores;
        final List<FormatoDTO> formatos;
        final CartaOpcaoDTO comandante;
        FormData(List<JogadorDTO> jogadores, List<FormatoDTO> formatos, CartaOpcaoDTO comandante) {
            this.jogadores = jogadores; this.formatos = formatos; this.comandante = comandante;
        }
    }

    private void mostrarFormulario(DeckDTO original, FormData data) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this),
                original == null ? "Novo deck" : "Editar deck", JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setSize(900, 610);
        dialog.setMinimumSize(new Dimension(820, 570));
        dialog.setLocationRelativeTo(this);
        dialog.getContentPane().setBackground(Theme.BG);
        dialog.setLayout(new BorderLayout(0, 12));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(24, 28, 0, 28));
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(original == null ? "Criar novo deck" : "Editar deck");
        title.setForeground(Theme.TEXT);
        title.setFont(Theme.font(22, Font.BOLD));
        JLabel subtitle = new JLabel("Organize as informações principais e escolha o comandante em áreas separadas.");
        subtitle.setForeground(Theme.MUTED);
        subtitle.setFont(Theme.font(11, Font.PLAIN));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(subtitle);
        dialog.add(header, BorderLayout.NORTH);

        JTextField name = input(original == null ? "" : original.getNome());
        JComboBox<JogadorDTO> player = new JComboBox<>(data.jogadores.toArray(new JogadorDTO[0]));
        JComboBox<FormatoDTO> format = new JComboBox<>(data.formatos.toArray(new FormatoDTO[0]));
        Theme.styleCombo(player);
        Theme.styleCombo(format);
        player.setPreferredSize(new Dimension(360, 42));
        format.setPreferredSize(new Dimension(360, 42));
        player.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        format.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        if (original != null) {
            for (int i = 0; i < player.getItemCount(); i++) if (player.getItemAt(i).getId() == original.getJogadorId()) player.setSelectedIndex(i);
            for (int i = 0; i < format.getItemCount(); i++) if (format.getItemAt(i).getId() == original.getFormatoId()) format.setSelectedIndex(i);
        }

        CartaOpcaoDTO[] commander = {data.comandante};
        JPanel body = new JPanel(new GridLayout(1, 2, 16, 0));
        body.setOpaque(false);
        body.setBorder(BorderFactory.createEmptyBorder(8, 28, 8, 28));

        RoundedPanel details = new RoundedPanel(Theme.SURFACE, 17, Theme.BORDER);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        JLabel detailsTitle = sectionTitle("Informações do deck", "Dados usados para identificar e organizar sua lista.");
        details.add(detailsTitle);
        details.add(Box.createVerticalStrut(22));
        details.add(fieldBlock("NOME DO DECK", name, "Ex.: Grixis Pirates, Mono Green Stompy..."));
        details.add(Box.createVerticalStrut(18));
        details.add(fieldBlock("JOGADOR RESPONSÁVEL", player, "Selecione quem é o proprietário deste deck."));
        details.add(Box.createVerticalStrut(18));
        details.add(fieldBlock("FORMATO", format, "As regras e a validação serão baseadas neste formato."));
        details.add(Box.createVerticalGlue());
        JLabel mandatory = new JLabel("* Campos obrigatórios");
        mandatory.setForeground(Theme.MUTED);
        mandatory.setFont(Theme.font(10, Font.PLAIN));
        details.add(mandatory);

        RoundedPanel commanderCard = new RoundedPanel(Theme.SURFACE, 17, Theme.BORDER);
        commanderCard.setLayout(new BorderLayout(0, 16));
        commanderCard.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        commanderCard.add(sectionTitle("Comandante", "Escolha uma carta elegível para liderar o deck."), BorderLayout.NORTH);
        JPanel commanderContent = new JPanel();
        commanderContent.setOpaque(false);
        commanderContent.setLayout(new BoxLayout(commanderContent, BoxLayout.Y_AXIS));
        JPanel emblem = new RoundedPanel(new Color(126, 105, 255, 30), 16, new Color(126, 105, 255, 70));
        emblem.setPreferredSize(new Dimension(74, 74));
        emblem.setMaximumSize(new Dimension(74, 74));
        emblem.setLayout(new BorderLayout());
        JLabel glyph = new JLabel();
        glyph.setHorizontalAlignment(SwingConstants.CENTER);
        glyph.setVerticalAlignment(SwingConstants.CENTER);
        glyph.setIcon(new MtgIcon("crown", Theme.ACCENT_2, 38));
        emblem.add(glyph, BorderLayout.CENTER);
        emblem.setAlignmentX(LEFT_ALIGNMENT);
        JLabel commanderName = new JLabel();
        commanderName.setForeground(Theme.TEXT);
        commanderName.setFont(Theme.font(16, Font.BOLD));
        JLabel commanderType = new JLabel();
        commanderType.setForeground(Theme.MUTED);
        commanderType.setFont(Theme.font(10, Font.PLAIN));
        JLabel commanderIdentity = new JLabel();
        commanderIdentity.setForeground(Theme.ACCENT_2);
        commanderIdentity.setFont(Theme.font(11, Font.BOLD));
        commanderName.setAlignmentX(LEFT_ALIGNMENT);
        commanderType.setAlignmentX(LEFT_ALIGNMENT);
        commanderIdentity.setAlignmentX(LEFT_ALIGNMENT);
        commanderContent.add(emblem);
        commanderContent.add(Box.createVerticalStrut(19));
        commanderContent.add(commanderName);
        commanderContent.add(Box.createVerticalStrut(6));
        commanderContent.add(commanderType);
        commanderContent.add(Box.createVerticalStrut(10));
        commanderContent.add(commanderIdentity);
        commanderContent.add(Box.createVerticalGlue());
        JPanel commanderActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        commanderActions.setOpaque(false);
        ActionButton choose = new ActionButton("Buscar comandante", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        ActionButton clear = new ActionButton("Remover", Theme.SURFACE_2, Theme.BORDER, Theme.MUTED);
        commanderActions.add(choose);
        commanderActions.add(clear);
        JPanel commanderCenter = new JPanel(new BorderLayout(0, 18));
        commanderCenter.setOpaque(false);
        commanderCenter.add(commanderContent, BorderLayout.CENTER);
        commanderCenter.add(commanderActions, BorderLayout.SOUTH);
        commanderCard.add(commanderCenter, BorderLayout.CENTER);

        Runnable updateCommander = () -> {
            if (commander[0] == null) {
                commanderName.setText("Nenhum comandante selecionado");
                commanderType.setText("Este campo pode ficar vazio em formatos sem comandante.");
                commanderIdentity.setText("Identidade de cores: —");
            } else {
                commanderName.setText(commander[0].getNome());
                commanderType.setText(commander[0].getTipo() == null ? "" : commander[0].getTipo());
                commanderIdentity.setText("Identidade de cores: " + colorIdentity(commander[0].getIdentidadeCor()));
            }
        };
        updateCommander.run();
        choose.addActionListener(e -> {
            CartaOpcaoDTO selected = selecionarCarta(dialog, true);
            if (selected != null) { commander[0] = selected; updateCommander.run(); }
        });
        clear.addActionListener(e -> { commander[0] = null; updateCommander.run(); });

        body.add(details);
        body.add(commanderCard);
        dialog.add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(4, 28, 22, 28));
        JLabel hint = new JLabel("Depois de salvar, abra a composição para adicionar as cartas do deck.");
        hint.setForeground(Theme.MUTED);
        hint.setFont(Theme.font(10, Font.PLAIN));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton save = new ActionButton("Salvar deck", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        save.addActionListener(e -> {
            JogadorDTO selectedPlayer = (JogadorDTO) player.getSelectedItem();
            FormatoDTO selectedFormat = (FormatoDTO) format.getSelectedItem();
            if (name.getText().isBlank() || selectedPlayer == null || selectedFormat == null) {
                Theme.warning(dialog, "Campos obrigatórios", "Informe o nome, o jogador e o formato do deck.");
                return;
            }
            save.setEnabled(false);
            save.setText("Salvando...");
            DeckDTO deck = original == null ? new DeckDTO() : original;
            deck.setNome(name.getText());
            deck.setJogadorId(selectedPlayer.getId());
            deck.setFormatoId(selectedFormat.getId());
            deck.setComandanteId(commander[0] == null ? null : commander[0].getId());
            UiTasks.run(dialog, () -> { bo.salvar(deck); return Boolean.TRUE; }, ignored -> {
                dialog.dispose();
                recarregar();
                onChanged.run();
                Theme.success(this, "Deck salvo", "Deck cadastrado com sucesso. Agora adicione as cartas à composição.");
            }, ex -> {
                save.setEnabled(true);
                save.setText("Salvar deck");
                Theme.warning(dialog, "Não foi possível salvar", ex.getMessage());
            });
        });
        actions.add(cancel);
        actions.add(save);
        footer.add(hint, BorderLayout.WEST);
        footer.add(actions, BorderLayout.EAST);
        dialog.add(footer, BorderLayout.SOUTH);
        dialog.getRootPane().setDefaultButton(save);
        dialog.setVisible(true);
    }

    private JLabel sectionTitle(String title, String subtitle) {
        JLabel label = new JLabel("<html><div style='font-size:14px;font-weight:700'>" + title
                + "</div><div style='font-size:10px;color:#8F9DB4;margin-top:4px'>" + subtitle + "</div></html>");
        label.setForeground(Theme.TEXT);
        label.setFont(Theme.font(13, Font.BOLD));
        return label;
    }

    private JPanel fieldBlock(String title, java.awt.Component field, String description) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(title);
        label.setForeground(Theme.MUTED);
        label.setFont(Theme.font(9, Font.BOLD));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        panel.add(label);
        panel.add(Box.createVerticalStrut(7));
        panel.add(field);
        panel.add(Box.createVerticalStrut(5));
        JLabel hint = new JLabel(description);
        hint.setForeground(new Color(112, 126, 149));
        hint.setFont(Theme.font(9, Font.PLAIN));
        panel.add(hint);
        return panel;
    }

    private String colorIdentity(String identity) {
        return identity == null || identity.isBlank() ? "Colorless" : identity;
    }

    private String inputText(String value) { return value == null ? "" : value; }

    private JTextField input(String value) {
        JTextField field = new JTextField(inputText(value));
        field.setFont(Theme.font(12, Font.PLAIN));
        field.setForeground(Theme.TEXT);
        field.setCaretColor(Theme.TEXT);
        field.setBackground(Theme.SURFACE_2);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        field.setPreferredSize(new Dimension(350, 42));
        return field;
    }

    private CartaOpcaoDTO selecionarCarta(java.awt.Window owner, boolean comandante) {
        CartaSearchDialog dialog = new CartaSearchDialog(owner, bo, comandante);
        dialog.setVisible(true);
        return dialog.getSelecionada();
    }

    private void composicao() {
        DeckDTO deck = selecionado();
        if (deck == null) return;
        new DeckComposicaoDialog(SwingUtilities.getWindowAncestor(this), deck, bo, () -> {
            recarregar();
            onChanged.run();
        }).setVisible(true);
    }

    private void importarLista() {
        DeckDTO deck = selecionado();
        if (deck == null) {
            Theme.warning(this, "Selecione um deck", "Selecione o deck que receberá a lista importada.");
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Importar lista de deck");
        chooser.setFileFilter(new FileNameExtensionFilter("Listas de deck (*.txt, *.dek, *.dec)", "txt", "dek", "dec"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        final ParsedDeckList parsed;
        try {
            parsed = parseDeckList(Files.readString(chooser.getSelectedFile().toPath(), StandardCharsets.UTF_8));
        } catch (IOException ex) {
            Theme.error(this, "Falha ao ler arquivo", ex.getMessage());
            return;
        } catch (IllegalArgumentException ex) {
            Theme.warning(this, "Lista inválida", ex.getMessage());
            return;
        }

        if (parsed.deckCards.isEmpty() && (parsed.commanderName == null || parsed.commanderName.isBlank())) {
            Theme.warning(this, "Lista vazia", "O arquivo não contém cartas no formato quantidade + nome.");
            return;
        }

        Set<String> names = new LinkedHashSet<>(parsed.deckCards.keySet());
        if (parsed.commanderName != null && !parsed.commanderName.isBlank()) names.add(parsed.commanderName);
        count.setText("Localizando cartas no catálogo...");
        UiTasks.run(this, () -> bo.buscarCartasPorNomes(new ArrayList<>(names)), found -> {
            Map<String, List<CartaOpcaoDTO>> byName = new LinkedHashMap<>();
            for (CartaOpcaoDTO card : found) {
                addCardAlias(byName, card.getNome(), card);
                addCardAlias(byName, card.getNomeLocalizado(), card);
            }
            List<String> missing = new ArrayList<>();
            for (String name : names) {
                if (!byName.containsKey(normalizeCardName(name))) missing.add(name);
            }
            if (!missing.isEmpty()) {
                Theme.warning(this, "Cartas não encontradas", "Não foi possível localizar estas cartas no catálogo:\n\n"
                        + String.join("\n", missing.subList(0, Math.min(15, missing.size())))
                        + (missing.size() > 15 ? "\n... e mais " + (missing.size() - 15) + " carta(s)." : "")
                        + "\n\nConfira os nomes ou importe a base do Scryfall antes de continuar.");
                count.setText(decks.size() + " decks cadastrados");
                return;
            }

            Map<String, CartaOpcaoDTO> resolved = new LinkedHashMap<>();
            for (String requestedName : names) {
                List<CartaOpcaoDTO> candidates = byName.get(normalizeCardName(requestedName));
                CartaOpcaoDTO choice;
                if (candidates.size() == 1) choice = candidates.get(0);
                else choice = escolherCartaAmbigua(candidates, "Há mais de uma carta correspondente a '" + requestedName + "'. Selecione a correta.");
                if (choice == null) {
                    count.setText(decks.size() + " decks cadastrados");
                    return;
                }
                resolved.put(normalizeCardName(requestedName), choice);
            }

            CartaOpcaoDTO commander = null;
            if (parsed.commanderName != null && !parsed.commanderName.isBlank()) {
                commander = resolved.get(normalizeCardName(parsed.commanderName));
            }
            if (commander == null) {
                List<CartaOpcaoDTO> commanderOptions = new ArrayList<>();
                Set<Long> commanderIds = new LinkedHashSet<>();
                for (CartaOpcaoDTO option : resolved.values()) {
                    if (commanderIds.add(option.getId())) commanderOptions.add(option);
                }
                commander = escolherCartaAmbigua(commanderOptions,
                        "Selecione qual carta da lista será o comandante deste deck.");
            }
            if (commander == null) {
                count.setText(decks.size() + " decks cadastrados");
                return;
            }

            List<DeckCartaDTO> composition = new ArrayList<>();
            boolean commanderRemoved = false;
            for (Map.Entry<String, Integer> entry : parsed.deckCards.entrySet()) {
                CartaOpcaoDTO card = resolved.get(normalizeCardName(entry.getKey()));
                int amount = entry.getValue();
                if (!commanderRemoved && card.getId() == commander.getId()) {
                    amount--;
                    commanderRemoved = true;
                }
                if (amount <= 0) continue;
                DeckCartaDTO item = new DeckCartaDTO();
                item.setCartaId(card.getId());
                item.setNomeCarta(card.getNome());
                item.setTipoCarta(card.getTipo());
                item.setIdentidadeCor(card.getIdentidadeCor());
                item.setQuantidade(amount);
                composition.add(item);
            }

            String detail = "Comandante: " + commander.getNome() + "\nCartas na lista principal: "
                    + composition.stream().mapToInt(DeckCartaDTO::getQuantidade).sum()
                    + "\n\nA composição atual será substituída. O restante dos dados do deck será preservado.";
            if (!Theme.confirm(this, "Confirmar importação", "Importar lista para '" + deck.getNome() + "'?",
                    detail, "Substituir lista", "Cancelar")) {
                count.setText(decks.size() + " decks cadastrados");
                return;
            }

            count.setText("Importando composição...");
            Long commanderId = commander.getId();
            UiTasks.run(this, () -> {
                bo.substituirLista(deck.getId(), commanderId, composition);
                return Boolean.TRUE;
            }, ignored -> {
                recarregar();
                onChanged.run();
                Theme.success(this, "Lista importada", "O comandante e "
                        + composition.stream().mapToInt(DeckCartaDTO::getQuantidade).sum()
                        + " cartas da lista principal foram importados.");
            }, ex -> {
                count.setText(decks.size() + " decks cadastrados");
                Theme.error(this, "Falha na importação", ex.getMessage());
            });
        }, ex -> {
            count.setText(decks.size() + " decks cadastrados");
            Theme.error(this, "Falha ao localizar cartas", ex.getMessage());
        });
    }

    private void exportarLista() {
        DeckDTO deck = selecionado();
        if (deck == null) {
            Theme.warning(this, "Selecione um deck", "Selecione o deck que deseja exportar.");
            return;
        }
        Object[] formats = {"Lista simples (LigaMagic) — quantidade + nome", "Formato MTG Manager — Commander e Deck separados"};
        Object selectedFormat = escolherOpcao("Formato de exportação", "Escolha como deseja exportar a lista.", formats);
        if (selectedFormat == null) return;

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Exportar deck");
        chooser.setSelectedFile(new java.io.File(deck.getNome().replaceAll("[^a-zA-Z0-9._-]", "_") + ".txt"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        java.io.File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".txt")) {
            file = new java.io.File(file.getParentFile(), file.getName() + ".txt");
        }
        final java.io.File target = file;
        count.setText("Preparando exportação...");
        UiTasks.run(this, () -> {
            List<DeckCartaDTO> cards = bo.listarCartas(deck.getId());
            StringBuilder text = new StringBuilder();
            boolean simple = formats[0].equals(selectedFormat);
            if (!simple) {
                text.append("Commander: ").append(deck.getComandanteNome() == null ? "" : deck.getComandanteNome())
                    .append("\n\nDeck:\n");
            }
            if (deck.getComandanteNome() != null && !deck.getComandanteNome().isBlank()) {
                text.append("1 ").append(deck.getComandanteNome()).append("\n");
            }
            for (DeckCartaDTO card : cards) {
                text.append(card.getQuantidade()).append(' ').append(card.getNomeCarta()).append('\n');
            }
            Files.writeString(target.toPath(), text.toString(), StandardCharsets.UTF_8);
            return cards.size();
        }, total -> {
            count.setText(decks.size() + " decks cadastrados");
            Theme.success(this, "Deck exportado", "Arquivo salvo em:\n" + target.getAbsolutePath()
                    + "\n\n" + total + " tipo(s) de carta exportado(s).");
        }, ex -> {
            count.setText(decks.size() + " decks cadastrados");
            Theme.error(this, "Falha na exportação", ex.getMessage());
        });
    }

    private Object escolherOpcao(String title, String message, Object[] options) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        JPanel root = new JPanel(new BorderLayout(0, 15));
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(18, 20, 16, 20)));
        JLabel label = new JLabel("<html>" + message.replace("\n", "<br>") + "</html>");
        label.setForeground(Theme.TEXT); label.setFont(Theme.font(12, Font.BOLD));
        JComboBox<Object> combo = new JComboBox<>(options);
        estilizarCombo(combo);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); buttons.setOpaque(false);
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton ok = new ActionButton("Continuar", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        final Object[] result = {null};
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> { result[0] = combo.getSelectedItem(); dialog.dispose(); });
        buttons.add(cancel); buttons.add(ok);
        root.add(label, BorderLayout.NORTH); root.add(combo, BorderLayout.CENTER); root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root); dialog.pack(); dialog.setSize(Math.max(520, dialog.getWidth()), dialog.getHeight() + 10);
        dialog.setLocationRelativeTo(this); dialog.setVisible(true);
        return result[0];
    }

    private CartaOpcaoDTO escolherCartaAmbigua(List<CartaOpcaoDTO> options, String message) {
        if (options == null || options.isEmpty()) return null;
        if (options.size() == 1) return options.get(0);
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "Selecionar carta", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        JPanel root = new JPanel(new BorderLayout(0, 15));
        root.setBackground(Theme.SURFACE);
        root.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(18, 20, 16, 20)));
        JLabel label = new JLabel("<html>" + message + "</html>");
        label.setForeground(Theme.TEXT); label.setFont(Theme.font(12, Font.BOLD));
        JComboBox<CartaOpcaoDTO> combo = new JComboBox<>(new DefaultComboBoxModel<>(options.toArray(new CartaOpcaoDTO[0])));
        estilizarCombo(combo);
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                JLabel cell = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                cell.setOpaque(true); cell.setFont(Theme.font(11, Font.PLAIN));
                cell.setForeground(selected ? Color.WHITE : Theme.TEXT);
                cell.setBackground(selected ? new Color(72, 65, 135) : Theme.SURFACE_2);
                if (value instanceof CartaOpcaoDTO card) {
                    cell.setText(card.getNome() + "  •  " + (card.getTipo() == null ? "" : card.getTipo())
                            + "  •  " + colorIdentity(card.getIdentidadeCor()) + "  •  ID " + card.getId());
                }
                return cell;
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); buttons.setOpaque(false);
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton ok = new ActionButton("Selecionar", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        final CartaOpcaoDTO[] result = {null};
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> { result[0] = (CartaOpcaoDTO) combo.getSelectedItem(); dialog.dispose(); });
        buttons.add(cancel); buttons.add(ok);
        root.add(label, BorderLayout.NORTH); root.add(combo, BorderLayout.CENTER); root.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(root); dialog.pack(); dialog.setSize(Math.max(610, dialog.getWidth()), dialog.getHeight() + 10);
        dialog.setLocationRelativeTo(this); dialog.setVisible(true);
        return result[0];
    }

    private void estilizarCombo(JComboBox<?> combo) {
        combo.setFont(Theme.font(11, Font.PLAIN));
        combo.setForeground(Theme.TEXT); combo.setBackground(Theme.SURFACE_2);
        combo.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        combo.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;
            @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                JLabel cell = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                cell.setOpaque(true); cell.setFont(Theme.font(11, Font.PLAIN));
                cell.setForeground(selected ? Color.WHITE : Theme.TEXT);
                cell.setBackground(selected ? new Color(72, 65, 135) : Theme.SURFACE_2);
                return cell;
            }
        });
    }

    private ParsedDeckList parseDeckList(String content) {
        ParsedDeckList parsed = new ParsedDeckList();
        String section = "DECK";
        java.util.regex.Pattern quantityPattern = java.util.regex.Pattern.compile("^(\\d+)\\s*x?\\s+(.+?)\\s*$", java.util.regex.Pattern.CASE_INSENSITIVE);
        for (String raw : content.split("\\R")) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith(";") || line.startsWith("[") ) continue;
            String lower = line.toLowerCase(java.util.Locale.ROOT);
            if (lower.startsWith("//")) lower = lower.substring(2).trim(); // compatibilidade com listas antigas
            if (lower.equals("commander") || lower.equals("commanders") || lower.equals("commander:")) { section = "COMMANDER"; continue; }
            if (lower.startsWith("commander:")) {
                section = "DECK";
                String value = line.substring(line.indexOf(':') + 1).trim();
                Matcher m = quantityPattern.matcher(value);
                if (m.matches()) value = m.group(2).trim();
                if (!value.isBlank()) parsed.commanderName = value;
                continue;
            }
            if (lower.equals("deck") || lower.equals("decklist") || lower.equals("decklist:") || lower.equals("deck:")) { section = "DECK"; continue; }
            if (lower.startsWith("deck:") || lower.startsWith("decklist:")) { section = "DECK"; continue; }
            if (lower.startsWith("sideboard") || lower.startsWith("maybeboard")) { section = "IGNORE"; continue; }
            Matcher matcher = quantityPattern.matcher(line);
            if (!matcher.matches()) continue;
            int quantity;
            try { quantity = Integer.parseInt(matcher.group(1)); }
            catch (NumberFormatException ex) { throw new IllegalArgumentException("Quantidade inválida na linha: " + line); }
            if (quantity <= 0 || quantity > 250) throw new IllegalArgumentException("Quantidade fora do intervalo permitido na linha: " + line);
            String name = matcher.group(2).trim();
            if (section.equals("COMMANDER")) {
                if (parsed.commanderName == null) parsed.commanderName = name;
            } else if (!section.equals("IGNORE")) {
                parsed.deckCards.merge(name, quantity, Integer::sum);
            }
        }
        if (parsed.deckCards.size() > 250) throw new IllegalArgumentException("A lista contém mais de 250 nomes de cartas diferentes.");
        return parsed;
    }

    private void addCardAlias(Map<String, List<CartaOpcaoDTO>> byName, String alias, CartaOpcaoDTO card) {
        String key = normalizeCardName(alias);
        if (key.isBlank()) return;
        List<CartaOpcaoDTO> list = byName.computeIfAbsent(key, ignored -> new ArrayList<>());
        if (list.stream().noneMatch(existing -> existing.getId() == card.getId())) list.add(card);
    }

    private String normalizeCardName(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }

    private static class ParsedDeckList {
        final Map<String, Integer> deckCards = new LinkedHashMap<>();
        String commanderName;
    }

    private void arquivar() {
        DeckDTO deck = selecionado();
        if (deck == null) return;
        if (!Theme.confirm(this, "Arquivar deck", "Deseja arquivar o deck " + deck.getNome() + "?",
                "O deck deixará de aparecer na lista principal, mas seu histórico será preservado.", "Arquivar", "Cancelar")) return;
        UiTasks.run(this, () -> { bo.excluir(deck.getId()); return Boolean.TRUE; }, ignored -> {
            recarregar();
            onChanged.run();
            Theme.success(this, "Deck arquivado", "O deck foi arquivado e seu histórico foi preservado.");
        }, ex -> Theme.error(this, "Falha ao arquivar", ex.getMessage()));
    }
}

class CartaSearchDialog extends JDialog {
    private final DeckBO bo;
    private final boolean comandante;
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"ID", "Carta", "Identidade", "Tipo"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final SearchField search = new SearchField("Digite pelo menos 2 caracteres do nome...");
    private final JLabel status = new JLabel("Digite um nome e pressione Buscar.");
    private final List<CartaOpcaoDTO> resultados = new ArrayList<>();
    private final AtomicLong request = new AtomicLong();
    private final Timer timer;
    private CartaOpcaoDTO selecionada;

    CartaSearchDialog(java.awt.Window owner, DeckBO bo, boolean comandante) {
        super(owner, "Buscar carta", ModalityType.APPLICATION_MODAL);
        this.bo = bo;
        this.comandante = comandante;
        setUndecorated(true);
        setSize(760, 560);
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout(0, 10));
        timer = new Timer(350, e -> buscar());
        timer.setRepeats(false);
        add(header(), BorderLayout.NORTH);
        add(conteudo(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { timer.restart(); }
            public void removeUpdate(DocumentEvent e) { timer.restart(); }
            public void changedUpdate(DocumentEvent e) { timer.restart(); }
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) confirmar(); }
        });
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 8, 20));
        JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel(comandante ? "Selecionar comandante" : "Buscar carta");
        title.setForeground(Theme.TEXT); title.setFont(Theme.font(18, Font.BOLD));
        JLabel subtitle = new JLabel(comandante ? "Pesquise apenas cartas que podem ser comandantes." : "Pesquise na base de cartas importada.");
        subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(10, Font.PLAIN));
        text.add(title); text.add(Box.createVerticalStrut(4)); text.add(subtitle);
        JPanel controls = new JPanel(new BorderLayout(7, 0)); controls.setOpaque(false);
        search.setPreferredSize(new Dimension(330, 40));
        ActionButton find = new ActionButton("Buscar", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        find.addActionListener(e -> buscar());
        controls.add(search, BorderLayout.CENTER); controls.add(find, BorderLayout.EAST);
        panel.add(text, BorderLayout.NORTH); panel.add(controls, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel conteudo() {
        JPanel panel = new JPanel(new BorderLayout(0, 7));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        table.setRowHeight(39); table.setBackground(Theme.SURFACE); table.setForeground(Theme.TEXT);
        table.setFont(Theme.font(11, Font.PLAIN)); table.setGridColor(Theme.BORDER);
        table.getTableHeader().setBackground(Theme.SIDEBAR); table.getTableHeader().setForeground(Theme.MUTED);
        table.getTableHeader().setFont(Theme.font(9, Font.BOLD));
        for (int i = 0; i < table.getColumnCount(); i++) table.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        table.getColumnModel().getColumn(0).setMaxWidth(60);
        JScrollPane scroll = new JScrollPane(table); scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.getViewport().setBackground(Theme.SURFACE);
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 15, Theme.BORDER); card.setLayout(new BorderLayout()); card.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8)); card.add(scroll);
        status.setForeground(Theme.MUTED); status.setFont(Theme.font(10, Font.PLAIN));
        panel.add(status, BorderLayout.NORTH); panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private JPanel footer() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12)); panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 18, 8, 18));
        ActionButton cancel = new ActionButton("Cancelar", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        ActionButton select = new ActionButton("Selecionar carta", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        cancel.addActionListener(e -> dispose()); select.addActionListener(e -> confirmar());
        panel.add(cancel); panel.add(select); return panel;
    }

    private void buscar() {
        String term = search.getText().trim();
        if (term.length() < 2) {
            status.setText("Digite pelo menos 2 caracteres para pesquisar.");
            return;
        }
        long current = request.incrementAndGet();
        status.setText("Pesquisando...");
        UiTasks.run(this, () -> bo.buscarCartas(term, 80), list -> {
            if (current != request.get()) return;
            resultados.clear(); model.setRowCount(0);
            for (CartaOpcaoDTO card : list) {
                if (comandante && !(card.isPodeSerComandante() || (card.getTipo() != null && card.getTipo().contains("Legendary Creature")))) continue;
                resultados.add(card);
                model.addRow(new Object[] {card.getId(), card.getNome(), colorIdentity(card.getIdentidadeCor()), card.getTipo()});
            }
            status.setText(resultados.size() + " resultado(s). Dê dois cliques em uma carta para selecioná-la.");
        }, ex -> status.setText("Falha na busca: " + ex.getMessage()));
    }

    private String colorIdentity(String value) { return value == null || value.isBlank() ? "Colorless" : value; }

    private void confirmar() {
        int row = table.getSelectedRow();
        if (row < 0) { Theme.warning(this, "Selecione uma carta", "Escolha uma carta na lista de resultados."); return; }
        selecionada = resultados.get(table.convertRowIndexToModel(row));
        dispose();
    }

    CartaOpcaoDTO getSelecionada() { return selecionada; }
}

class DeckComposicaoDialog extends JDialog {
    private final DeckDTO deck;
    private final DeckBO bo;
    private final Runnable changed;
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {"ID", "Carta", "Identidade", "Quantidade"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private final SearchField search = new SearchField("Buscar carta pelo nome...");
    private final DefaultTableModel results = new DefaultTableModel(new Object[] {"ID", "Carta", "Identidade", "Tipo"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable resultTable = new JTable(results);
    private final JLabel totalLabel = new JLabel("Carregando composição...");
    private final JSpinner quantity = new JSpinner(new SpinnerNumberModel(1, 1, 99, 1));
    private final AtomicLong searchSequence = new AtomicLong();
    private final Timer searchTimer;

    DeckComposicaoDialog(java.awt.Window owner, DeckDTO deck, DeckBO bo, Runnable changed) {
        super(owner, "Composição — " + deck.getNome(), ModalityType.APPLICATION_MODAL);
        this.deck = deck;
        this.bo = bo;
        this.changed = changed;
        setUndecorated(true);
        setSize(1040, 700);
        setMinimumSize(new Dimension(940, 640));
        setLocationRelativeTo(owner);
        getContentPane().setBackground(Theme.BG);
        setLayout(new BorderLayout(12, 12));
        searchTimer = new Timer(350, e -> buscar());
        searchTimer.setRepeats(false);
        add(header(), BorderLayout.NORTH);
        add(body(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void removeUpdate(DocumentEvent e) { searchTimer.restart(); }
            public void changedUpdate(DocumentEvent e) { searchTimer.restart(); }
        });
        recarregar();
    }

    private JPanel header() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 24, 0, 24));
        JPanel text = new JPanel(); text.setOpaque(false); text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Composição do deck"); title.setForeground(Theme.TEXT); title.setFont(Theme.font(19, Font.BOLD));
        JLabel subtitle = new JLabel(deck.getNome() + " • " + deck.getFormatoNome() + " • " + deck.getJogadorNome()); subtitle.setForeground(Theme.MUTED); subtitle.setFont(Theme.font(11, Font.PLAIN));
        JLabel hint = new JLabel("O comandante é contado separadamente da lista principal."); hint.setForeground(Theme.ACCENT_2); hint.setFont(Theme.font(10, Font.PLAIN));
        text.add(title); text.add(Box.createVerticalStrut(4)); text.add(subtitle); text.add(Box.createVerticalStrut(4)); text.add(hint);
        panel.add(text, BorderLayout.CENTER);
        return panel;
    }

    private JPanel body() {
        JPanel panel = new JPanel(new GridLayout(1, 2, 14, 0));
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder(0, 24, 0, 24));
        JPanel left = section("Cartas adicionadas", totalLabel);
        styleTable(table);
        JScrollPane compositionScroll = new JScrollPane(table); compositionScroll.setBorder(BorderFactory.createEmptyBorder()); compositionScroll.getViewport().setBackground(Theme.SURFACE);
        left.add(compositionScroll, BorderLayout.CENTER);
        ActionButton remove = new ActionButton("Remover selecionada", new Color(92, 43, 59), new Color(132, 52, 74), Color.WHITE);
        JPanel removeRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0)); removeRow.setOpaque(false); removeRow.add(remove);
        left.add(removeRow, BorderLayout.SOUTH);
        remove.addActionListener(e -> remover());

        JPanel right = section("Adicionar cartas", new JLabel("Pesquise no catálogo e selecione a quantidade."));
        JPanel tools = new JPanel(new BorderLayout(7, 0)); tools.setOpaque(false);
        tools.add(search, BorderLayout.CENTER);
        ActionButton find = new ActionButton("Buscar", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        tools.add(find, BorderLayout.EAST);
        right.add(tools, BorderLayout.NORTH);
        styleTable(resultTable);
        JScrollPane resultScroll = new JScrollPane(resultTable); resultScroll.setBorder(BorderFactory.createEmptyBorder()); resultScroll.getViewport().setBackground(Theme.SURFACE);
        right.add(resultScroll, BorderLayout.CENTER);
        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); addRow.setOpaque(false);
        JLabel quantityLabel = new JLabel("Quantidade"); quantityLabel.setForeground(Theme.MUTED); quantityLabel.setFont(Theme.font(10, Font.BOLD));
        quantity.setPreferredSize(new Dimension(72, 36));
        ActionButton add = new ActionButton("Adicionar ao deck", Theme.ACCENT, new Color(145, 128, 255), Color.WHITE);
        addRow.add(quantityLabel); addRow.add(quantity); addRow.add(add);
        right.add(addRow, BorderLayout.SOUTH);
        find.addActionListener(e -> buscar()); search.addActionListener(e -> buscar()); add.addActionListener(e -> adicionar());
        panel.add(left); panel.add(right);
        return panel;
    }

    private JPanel section(String title, JLabel sub) {
        RoundedPanel card = new RoundedPanel(Theme.SURFACE, 16, Theme.BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(13, 13, 13, 13));
        JPanel header = new JPanel(); header.setOpaque(false); header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        JLabel titleLabel = new JLabel(title); titleLabel.setForeground(Theme.TEXT); titleLabel.setFont(Theme.font(12, Font.BOLD));
        sub.setForeground(Theme.MUTED); sub.setFont(Theme.font(9, Font.PLAIN));
        header.add(titleLabel); header.add(Box.createVerticalStrut(4)); header.add(sub);
        card.add(header, BorderLayout.NORTH);
        return card;
    }

    private void styleTable(JTable target) {
        target.setRowHeight(37); target.setBackground(Theme.SURFACE); target.setForeground(Theme.TEXT);
        target.setFont(Theme.font(11, Font.PLAIN)); target.setGridColor(Theme.BORDER); target.setShowVerticalLines(false);
        target.getTableHeader().setBackground(Theme.SIDEBAR); target.getTableHeader().setForeground(Theme.MUTED); target.getTableHeader().setFont(Theme.font(9, Font.BOLD));
        for (int i = 0; i < target.getColumnCount(); i++) target.getColumnModel().getColumn(i).setCellRenderer(new DarkTableRenderer());
        target.getColumnModel().getColumn(0).setMaxWidth(65);
    }

    private JPanel footer() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 14));
        panel.setOpaque(false); panel.setBorder(BorderFactory.createEmptyBorder(0, 20, 5, 20));
        ActionButton close = new ActionButton("Concluir", Theme.SURFACE_2, Theme.BORDER, Theme.TEXT);
        close.addActionListener(e -> dispose()); panel.add(close); return panel;
    }

    private void recarregar() {
        totalLabel.setText("Atualizando composição...");
        UiTasks.run(this, () -> bo.listarCartas(deck.getId()), list -> {
            model.setRowCount(0);
            int total = 0;
            for (DeckCartaDTO item : list) {
                model.addRow(new Object[] {item.getCartaId(), item.getNomeCarta(), colorIdentity(item.getIdentidadeCor()), item.getQuantidade()});
                total += item.getQuantidade();
            }
            totalLabel.setText(list.size() + " tipos de carta • " + total + " cartas na lista (sem comandante)");
        }, ex -> Theme.error(this, "Falha ao carregar composição", ex.getMessage()));
    }

    private void buscar() {
        String term = search.getText().trim();
        if (term.length() < 2) return;
        long current = searchSequence.incrementAndGet();
        UiTasks.run(this, () -> bo.buscarCartas(term, 80), list -> {
            if (current != searchSequence.get()) return;
            results.setRowCount(0);
            for (CartaOpcaoDTO card : list) results.addRow(new Object[] {card.getId(), card.getNome(), colorIdentity(card.getIdentidadeCor()), card.getTipo()});
        }, ex -> Theme.error(this, "Falha na busca", ex.getMessage()));
    }

    private String colorIdentity(String value) { return value == null || value.isBlank() ? "Colorless" : value; }

    private void adicionar() {
        int row = resultTable.getSelectedRow();
        if (row < 0) { Theme.warning(this, "Selecione uma carta", "Selecione uma carta na lista de resultados."); return; }
        long id = ((Number) results.getValueAt(resultTable.convertRowIndexToModel(row), 0)).longValue();
        int qty = (Integer) quantity.getValue();
        UiTasks.run(this, () -> { bo.adicionarCarta(deck.getId(), id, qty); return Boolean.TRUE; }, ignored -> {
            recarregar(); changed.run();
            Theme.success(this, "Carta adicionada", "A composição do deck foi atualizada.");
        }, ex -> Theme.error(this, "Não foi possível adicionar", ex.getMessage()));
    }

    private void remover() {
        int row = table.getSelectedRow();
        if (row < 0) { Theme.warning(this, "Selecione uma carta", "Selecione uma carta da composição."); return; }
        long id = ((Number) model.getValueAt(table.convertRowIndexToModel(row), 0)).longValue();
        if (!Theme.confirm(this, "Remover carta", "Remover esta carta da composição?", null, "Remover", "Cancelar")) return;
        UiTasks.run(this, () -> { bo.removerCarta(deck.getId(), id); return Boolean.TRUE; }, ignored -> {
            recarregar(); changed.run();
        }, ex -> Theme.error(this, "Falha ao remover", ex.getMessage()));
    }
}

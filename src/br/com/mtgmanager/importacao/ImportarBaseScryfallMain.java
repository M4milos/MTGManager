package br.com.mtgmanager.importacao;

import java.io.File;
import java.util.Locale;

import javax.swing.JFileChooser;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Ponto de entrada separado para executar a carga inicial do Scryfall.
 * Eclipse: Run As > Java Application nesta classe.
 */
public class ImportarBaseScryfallMain {
    public static void main(String[] args) {
        File arquivo = args != null && args.length > 0 ? new File(args[0]) : selecionarArquivo();

        if (arquivo == null) {
            System.out.println("Importacao cancelada pelo usuario.");
            return;
        }

        System.out.println("Arquivo selecionado: " + arquivo.getAbsolutePath());
        System.out.println("A leitura e feita em streaming; nao e necessario descompactar o ZIP.");

        try {
            ScryfallImportacaoResultadoDTO resultado =
                    new ScryfallImportadorBO().importar(arquivo, System.out::println);

            System.out.println();
            System.out.println("IMPORTACAO CONCLUIDA");
            System.out.printf(Locale.ROOT, "Registros lidos: %,d%n", resultado.getRegistrosLidos());
            System.out.printf(Locale.ROOT, "Cartas canonicas novas: %,d%n", resultado.getCartasCanonicas());
            System.out.printf(Locale.ROOT, "Impressoes importadas/atualizadas: %,d%n", resultado.getImpressoes());
            System.out.printf(Locale.ROOT, "Registros sem Oracle ID: %,d%n", resultado.getRegistrosSemOracleId());
            System.out.printf(Locale.ROOT, "Faces importadas/atualizadas: %,d%n", resultado.getFaces());
            System.out.printf(Locale.ROOT, "Legalidades processadas: %,d%n", resultado.getLegalidades());
        } catch (Exception ex) {
            System.err.println("Falha na importacao: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    private static File selecionarArquivo() {
        final File[] selecionado = new File[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                JFileChooser chooser = new JFileChooser();
                chooser.setDialogTitle("Selecione o bulk JSON do Scryfall");
                chooser.setFileFilter(new FileNameExtensionFilter("Arquivo Scryfall (*.zip, *.json)", "zip", "json"));
                chooser.setAcceptAllFileFilterUsed(false);

                if (chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
                    selecionado[0] = chooser.getSelectedFile();
                }
            });
        } catch (Exception ex) {
            System.err.println("Nao foi possivel abrir o seletor de arquivos: " + ex.getMessage());
        }
        return selecionado[0];
    }
}

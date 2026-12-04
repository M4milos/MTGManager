package br.com.mtgmanager.importacao;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import br.com.mtgmanager.config.Conexao;

public class ScryfallImportadorBO {
    private static final String ORDEM_CORES = "WUBRG";
    private static final int TAMANHO_LOTE = 500;
    private static final int QUANTIDADE_THREADS_IMPRESSOES = 2;
    private static final int LOTES_NA_FILA = 4;

    public ScryfallImportacaoResultadoDTO importar(File arquivo, Consumer<String> progresso)
            throws IOException, SQLException {
        if (arquivo == null || !arquivo.isFile()) {
            throw new IllegalArgumentException("Selecione um arquivo .json ou .zip valido.");
        }

        Consumer<String> callback = progresso == null ? mensagem -> { } : progresso;

        callback.accept("Analisando o arquivo e consolidando cartas por Oracle ID... ");
        AnaliseArquivo analise = analisarArquivo(arquivo);
        callback.accept(String.format(Locale.ROOT,
                "Analise concluida: %,d cartas canonicas e %,d nomes ambiguos.",
                analise.cartasPorOracle.size(), analise.nomesAmbiguos.size()));

        ScryfallImportacaoResultadoDTO resultado = new ScryfallImportacaoResultadoDTO();
        ScryfallImportacaoDAO.CacheCartas cache;

        // Fase 1: grava as cartas canonicas em batches. Isso elimina um round-trip por carta.
        callback.accept("Gravando cartas canonicas em lotes... ");
        try (Connection conexao = Conexao.obterConexao();
             ScryfallImportacaoDAO dao = new ScryfallImportacaoDAO(conexao)) {
            conexao.setAutoCommit(false);
            try {
                ScryfallImportacaoDAO.CacheCartas cacheInicial = dao.carregarCache();
                Set<String> legadasAgendadas = new HashSet<>();
                int processadas = 0;

                for (Map.Entry<String, ScryfallCartaDTO> item : analise.cartasPorOracle.entrySet()) {
                    String oracleId = item.getKey();
                    ScryfallCartaDTO carta = item.getValue();
                    ScryfallImportacaoDAO.CartaExistente existente = cacheInicial.porOracleId.get(oracleId);

                    if (existente == null) {
                        String nomeNormalizado = normalizarNome(carta.nome);
                        ScryfallImportacaoDAO.CartaExistente legada = null;
                        if (nomeNormalizado != null && !analise.nomesAmbiguos.contains(nomeNormalizado)) {
                            legada = cacheInicial.legadasPorNome.get(nomeNormalizado);
                        }

                        if (legada != null && legadasAgendadas.add(nomeNormalizado)) {
                            dao.atualizarCartaLegada(legada.id, carta);
                            cacheInicial.legadasPorNome.remove(nomeNormalizado);
                        } else {
                            dao.adicionarCarta(carta);
                            resultado.adicionarCartaCanonica();
                        }
                    } else {
                        // MERGE por Oracle ID: atualiza os dados existentes sem criar duplicidade.
                        dao.adicionarCarta(carta);
                    }

                    processadas++;
                    if (processadas % TAMANHO_LOTE == 0) {
                        dao.executarLotes();
                        conexao.commit();
                        callback.accept(String.format(Locale.ROOT,
                                "Cartas canonicas processadas: %,d / %,d",
                                processadas, analise.cartasPorOracle.size()));
                    }
                }

                dao.executarLotes();
                conexao.commit();

                // Recarrega o mapa uma vez, em vez de solicitar o ID a cada INSERT.
                cache = dao.carregarCache();

                // Fase 2: legalidades e faces tambem sao enviadas em batches.
                callback.accept("Gravando legalidades e faces em lotes... ");
                int cartasRelacionadas = 0;
                for (Map.Entry<String, ScryfallCartaDTO> item : analise.cartasPorOracle.entrySet()) {
                    ScryfallImportacaoDAO.CartaExistente existente = cache.porOracleId.get(item.getKey());
                    if (existente == null) continue;

                    ScryfallCartaDTO carta = item.getValue();
                    for (Map.Entry<String, String> legalidade : carta.legalidades.entrySet()) {
                        dao.adicionarLegalidade(existente.id, legalidade.getKey(), legalidade.getValue());
                    }
                    for (ScryfallFaceDTO face : carta.faces) {
                        dao.adicionarFace(existente.id, face);
                    }
                    resultado.adicionarLegalidades(carta.legalidades.size());
                    resultado.adicionarFaces(carta.faces.size());

                    cartasRelacionadas++;
                    if (cartasRelacionadas % TAMANHO_LOTE == 0) {
                        dao.executarLotes();
                        conexao.commit();
                        callback.accept(String.format(Locale.ROOT,
                                "Cartas relacionadas processadas: %,d / %,d",
                                cartasRelacionadas, analise.cartasPorOracle.size()));
                    }
                }
                dao.executarLotes();
                conexao.commit();
            } catch (Exception ex) {
                try {
                    conexao.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof SQLException) throw (SQLException) ex;
                if (ex instanceof RuntimeException) throw (RuntimeException) ex;
                throw new SQLException("Falha ao gravar cartas canonicas, legalidades ou faces.", ex);
            }
        }

        // Fase 3: impressões independentes são processadas por duas threads, cada uma com sua conexão.
        callback.accept("Importando impressoes com 2 threads e batches JDBC... ");
        importarImpressoesParalelo(arquivo, cache, resultado, callback);
        callback.accept("Importacao finalizada. " + mensagemProgresso(resultado));
        return resultado;
    }

    /**
     * Faz uma leitura inicial para identificar nomes ambiguos e selecionar uma unica
     * representacao canonica por Oracle ID. Prefere o registro em ingles.
     */
    private AnaliseArquivo analisarArquivo(File arquivo) throws IOException {
        Map<String, String> oraclePorNome = new HashMap<>();
        Set<String> ambiguos = new HashSet<>();
        Map<String, ScryfallCartaDTO> cartas = new java.util.LinkedHashMap<>();

        try (JsonArrayReader leitor = abrirJson(arquivo)) {
            Map<String, Object> registro;
            while ((registro = leitor.proximoObjeto()) != null) {
                String oracleId = texto(registro.get("oracle_id"));
                String nome = texto(registro.get("name"));
                if (oracleId == null || oracleId.isBlank()) continue;

                if (nome != null) {
                    String chave = normalizarNome(nome);
                    if (chave != null && !ambiguos.contains(chave)) {
                        String anterior = oraclePorNome.putIfAbsent(chave, oracleId.toLowerCase(Locale.ROOT));
                        if (anterior != null && !anterior.equalsIgnoreCase(oracleId)) {
                            oraclePorNome.remove(chave);
                            ambiguos.add(chave);
                        }
                    }
                }

                ScryfallCartaDTO carta = mapearCarta(registro);
                if (carta == null) continue;

                String chaveOracle = carta.oracleId.toLowerCase(Locale.ROOT);
                ScryfallCartaDTO atual = cartas.get(chaveOracle);
                if (atual == null ||
                        (!"en".equalsIgnoreCase(atual.idiomaOrigem) && "en".equalsIgnoreCase(carta.idiomaOrigem))) {
                    cartas.put(chaveOracle, carta);
                }
            }
        }
        return new AnaliseArquivo(ambiguos, cartas);
    }

    /**
     * Um produtor le o JSON em streaming e distribui lotes para dois consumidores.
     * Cada consumidor possui sua propria conexao JDBC; conexoes JDBC nao sao compartilhadas
     * entre threads.
     */
    private void importarImpressoesParalelo(File arquivo,
            ScryfallImportacaoDAO.CacheCartas cache,
            ScryfallImportacaoResultadoDTO resultado,
            Consumer<String> callback) throws IOException, SQLException {

        final java.util.concurrent.ArrayBlockingQueue<LoteImpressoes> fila =
                new java.util.concurrent.ArrayBlockingQueue<>(QUANTIDADE_THREADS_IMPRESSOES * LOTES_NA_FILA);
        final java.util.concurrent.atomic.AtomicReference<Throwable> falha =
                new java.util.concurrent.atomic.AtomicReference<>();
        final java.util.concurrent.atomic.AtomicLong gravadas = new java.util.concurrent.atomic.AtomicLong();
        final java.util.concurrent.atomic.AtomicLong proximoAviso = new java.util.concurrent.atomic.AtomicLong(5000);
        final java.util.concurrent.ExecutorService executor =
                java.util.concurrent.Executors.newFixedThreadPool(QUANTIDADE_THREADS_IMPRESSOES);
        List<java.util.concurrent.Future<?>> tarefas = new ArrayList<>();

        for (int i = 0; i < QUANTIDADE_THREADS_IMPRESSOES; i++) {
            tarefas.add(executor.submit(() -> {
                try (Connection conexao = Conexao.obterConexao();
                     ScryfallImportacaoDAO dao = new ScryfallImportacaoDAO(conexao)) {
                    conexao.setAutoCommit(false);

                    while (true) {
                        LoteImpressoes lote = fila.take();
                        if (lote.finalizador) break;

                        try {
                            for (ImpressaoPendente pendente : lote.itens) {
                                dao.adicionarImpressao(pendente.cartaId, pendente.impressao);
                            }
                            dao.executarLotes();
                            conexao.commit();
                        } catch (Exception ex) {
                            try {
                                conexao.rollback();
                            } catch (SQLException rollbackEx) {
                                ex.addSuppressed(rollbackEx);
                            }
                            throw ex;
                        }

                        long total = gravadas.addAndGet(lote.itens.size());
                        long proximo = proximoAviso.get();
                        if (total >= proximo && proximoAviso.compareAndSet(proximo, proximo + 5000)) {
                            callback.accept(String.format(Locale.ROOT,
                                    "Impressoes gravadas no Azure: %,d", total));
                        }
                    }
                } catch (Throwable ex) {
                    falha.compareAndSet(null, ex);
                    throw new RuntimeException("Falha em uma thread de importacao de impressoes.", ex);
                }
                return null;
            }));
        }

        boolean concluiu = false;
        try {
            int loteAtual = 0;
            List<ImpressaoPendente> lote = new ArrayList<>(TAMANHO_LOTE);

            try (JsonArrayReader leitor = abrirJson(arquivo)) {
                Map<String, Object> registro;
                while ((registro = leitor.proximoObjeto()) != null) {
                    verificarFalhaWorker(falha);
                    resultado.adicionarRegistroLido();

                    String oracleId = texto(registro.get("oracle_id"));
                    Long cartaId = null;
                    if (oracleId == null || oracleId.isBlank()) {
                        resultado.adicionarSemOracleId();
                    } else {
                        ScryfallImportacaoDAO.CartaExistente carta =
                                cache.porOracleId.get(oracleId.toLowerCase(Locale.ROOT));
                        if (carta != null) cartaId = carta.id;
                    }

                    lote.add(new ImpressaoPendente(cartaId, mapearImpressao(registro)));
                    resultado.adicionarImpressao();

                    if (lote.size() == TAMANHO_LOTE) {
                        enfileirar(fila, new LoteImpressoes(lote, false), falha);
                        lote = new ArrayList<>(TAMANHO_LOTE);
                        loteAtual++;
                    }

                    if (resultado.getRegistrosLidos() % 5000 == 0) {
                        callback.accept(String.format(Locale.ROOT,
                                "Registros lidos: %,d | lotes enviados: %,d",
                                resultado.getRegistrosLidos(), loteAtual));
                    }
                }
            }

            if (!lote.isEmpty()) {
                enfileirar(fila, new LoteImpressoes(lote, false), falha);
            }

            for (int i = 0; i < QUANTIDADE_THREADS_IMPRESSOES; i++) {
                enfileirar(fila, new LoteImpressoes(java.util.Collections.emptyList(), true), falha);
            }

            for (java.util.concurrent.Future<?> tarefa : tarefas) {
                try {
                    tarefa.get();
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable causa = ex.getCause() == null ? ex : ex.getCause();
                    Throwable raiz = causa.getCause() == null ? causa : causa.getCause();
                    if (raiz instanceof SQLException) throw (SQLException) raiz;
                    throw new SQLException("Falha ao gravar impressoes no Azure.", raiz);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new SQLException("Importacao interrompida enquanto aguardava as threads.", ex);
                }
            }
            concluiu = true;
        } finally {
            if (concluiu) executor.shutdown();
            else executor.shutdownNow();
        }

        callback.accept(String.format(Locale.ROOT,
                "Impressoes confirmadas no Azure: %,d", gravadas.get()));
    }

    private void enfileirar(java.util.concurrent.BlockingQueue<LoteImpressoes> fila,
            LoteImpressoes lote, java.util.concurrent.atomic.AtomicReference<Throwable> falha)
            throws SQLException, IOException {
        try {
            while (!fila.offer(lote, 1, java.util.concurrent.TimeUnit.SECONDS)) {
                verificarFalhaWorker(falha);
            }
            verificarFalhaWorker(falha);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Importacao interrompida durante o envio de um lote.", ex);
        }
    }

    private void verificarFalhaWorker(java.util.concurrent.atomic.AtomicReference<Throwable> falha)
            throws SQLException {
        Throwable erro = falha.get();
        if (erro != null) {
            throw new SQLException("Uma thread falhou durante a importacao. Os lotes ja confirmados foram preservados.", erro);
        }
    }

    private static final class AnaliseArquivo {
        final Set<String> nomesAmbiguos;
        final Map<String, ScryfallCartaDTO> cartasPorOracle;

        AnaliseArquivo(Set<String> nomesAmbiguos, Map<String, ScryfallCartaDTO> cartasPorOracle) {
            this.nomesAmbiguos = nomesAmbiguos;
            this.cartasPorOracle = cartasPorOracle;
        }
    }

    private static final class ImpressaoPendente {
        final Long cartaId;
        final ScryfallImpressaoDTO impressao;

        ImpressaoPendente(Long cartaId, ScryfallImpressaoDTO impressao) {
            this.cartaId = cartaId;
            this.impressao = impressao;
        }
    }

    private static final class LoteImpressoes {
        final List<ImpressaoPendente> itens;
        final boolean finalizador;

        LoteImpressoes(List<ImpressaoPendente> itens, boolean finalizador) {
            this.itens = itens;
            this.finalizador = finalizador;
        }
    }

    private JsonArrayReader abrirJson(File arquivo) throws IOException {
        InputStream entrada = new BufferedInputStream(new FileInputStream(arquivo), 1024 * 1024);

        if (arquivo.getName().toLowerCase(Locale.ROOT).endsWith(".zip")) {
            ZipInputStream zip = new ZipInputStream(entrada, StandardCharsets.UTF_8);
            ZipEntry entry;
            do {
                entry = zip.getNextEntry();
            } while (entry != null && entry.isDirectory());

            if (entry == null) {
                zip.close();
                throw new IOException("O ZIP nao contem um arquivo JSON.");
            }
            return new JsonArrayReader(new InputStreamReader(zip, StandardCharsets.UTF_8));
        }

        return new JsonArrayReader(new InputStreamReader(entrada, StandardCharsets.UTF_8));
    }

    private ScryfallCartaDTO mapearCarta(Map<String, Object> json) {
        String oracleId = texto(json.get("oracle_id"));
        if (oracleId == null || oracleId.isBlank()) return null;

        ScryfallCartaDTO carta = new ScryfallCartaDTO();
        carta.oracleId = oracleId;
        carta.nome = texto(json.get("name"));
        carta.idiomaOrigem = texto(json.get("lang"));

        List<Map<String, Object>> facesJson = listaDeObjetos(json.get("card_faces"));
        carta.faces = mapearFaces(facesJson);

        carta.tipoCarta = texto(json.get("type_line"));
        if (carta.tipoCarta == null || carta.tipoCarta.isBlank()) {
            carta.tipoCarta = juntarCampo(facesJson, "type_line");
        }

        carta.custoMana = texto(json.get("mana_cost"));
        if (carta.custoMana == null && !facesJson.isEmpty()) {
            carta.custoMana = texto(facesJson.get(0).get("mana_cost"));
        }
        carta.valorMana = decimal(json.get("cmc"));

        carta.textoRegras = texto(json.get("oracle_text"));
        if (carta.textoRegras == null || carta.textoRegras.isBlank()) {
            carta.textoRegras = juntarCampo(facesJson, "oracle_text");
        }

        carta.poder = texto(json.get("power"));
        carta.resistencia = texto(json.get("toughness"));
        if (carta.poder == null && !facesJson.isEmpty()) carta.poder = texto(facesJson.get(0).get("power"));
        if (carta.resistencia == null && !facesJson.isEmpty()) carta.resistencia = texto(facesJson.get(0).get("toughness"));

        carta.cores = normalizarCores(json.get("colors"));
        if (carta.cores.isEmpty() && !facesJson.isEmpty()) {
            Set<String> coresFaces = new HashSet<>();
            for (Map<String, Object> face : facesJson) {
                Object coresFace = face.get("colors");
                if (coresFace instanceof List) {
                    for (Object cor : (List<?>) coresFace) {
                        String valorCor = texto(cor);
                        if (valorCor != null) coresFaces.add(valorCor.toUpperCase(Locale.ROOT));
                    }
                }
            }
            carta.cores = normalizarCores(new ArrayList<>(coresFaces));
        }
        carta.identidadeCor = normalizarCores(json.get("color_identity"));
        carta.palavrasChave = juntarStrings(json.get("keywords"), " | ");
        carta.edhrecRank = inteiro(json.get("edhrec_rank"));
        carta.gameChanger = booleano(json.get("game_changer"));

        String tipo = carta.tipoCarta == null ? "" : carta.tipoCarta;
        String regras = carta.textoRegras == null ? "" : carta.textoRegras;
        boolean commanderLegal = "legal".equalsIgnoreCase(valorMapa(json.get("legalities"), "commander"));

        String tipoLower = tipo.toLowerCase(Locale.ROOT);
        carta.terrenoBasico = tipoLower.contains("basic") && tipoLower.contains("land");
        carta.podeSerComandante = commanderLegal &&
                (tipoLower.contains("legendary creature") ||
                 regras.toLowerCase(Locale.ROOT).contains("can be your commander"));

        String regrasLower = regras.toLowerCase(Locale.ROOT);
        if (carta.terrenoBasico ||
                regrasLower.contains("a deck can have any number of cards named")) {
            carta.limiteCopias = 99;
        } else if (regrasLower.contains("a deck can have up to seven cards named")) {
            carta.limiteCopias = 7;
        } else {
            carta.limiteCopias = 1;
        }

        Map<String, Object> legalidadesJson = mapa(json.get("legalities"));
        for (Map.Entry<String, Object> item : legalidadesJson.entrySet()) {
            String status = texto(item.getValue());
            if (status != null && !status.isBlank()) {
                carta.legalidades.put(item.getKey().toLowerCase(Locale.ROOT), status.toLowerCase(Locale.ROOT));
            }
        }

        return carta;
    }

    private List<ScryfallFaceDTO> mapearFaces(List<Map<String, Object>> facesJson) {
        List<ScryfallFaceDTO> faces = new ArrayList<>();
        int ordem = 1;
        for (Map<String, Object> json : facesJson) {
            ScryfallFaceDTO face = new ScryfallFaceDTO();
            face.ordem = ordem++;
            face.nome = texto(json.get("name"));
            face.custoMana = texto(json.get("mana_cost"));
            face.tipoCarta = texto(json.get("type_line"));
            face.textoRegras = texto(json.get("oracle_text"));
            face.poder = texto(json.get("power"));
            face.resistencia = texto(json.get("toughness"));
            face.imagemNormal = obterImagem(mapa(json.get("image_uris")), "normal");
            faces.add(face);
        }
        return faces;
    }

    private ScryfallImpressaoDTO mapearImpressao(Map<String, Object> json) {
        ScryfallImpressaoDTO p = new ScryfallImpressaoDTO();
        p.scryfallId = texto(json.get("id"));
        p.nome = texto(json.get("name"));
        p.codigoEdicao = texto(json.get("set"));
        p.nomeEdicao = texto(json.get("set_name"));
        p.tipoEdicao = texto(json.get("set_type"));
        p.numeroColetor = texto(json.get("collector_number"));
        p.raridade = texto(json.get("rarity"));
        p.idioma = texto(json.get("lang"));
        p.nomeImpresso = texto(json.get("printed_name"));
        p.tipoImpresso = texto(json.get("printed_type_line"));
        p.textoImpresso = texto(json.get("printed_text"));
        p.dataLancamento = data(json.get("released_at"));
        p.imagemNormal = obterImagem(mapa(json.get("image_uris")), "normal");
        p.imagemGrande = obterImagem(mapa(json.get("image_uris")), "large");

        if (p.imagemNormal == null || p.imagemGrande == null) {
            List<Map<String, Object>> faces = listaDeObjetos(json.get("card_faces"));
            if (!faces.isEmpty()) {
                Map<String, Object> imagensFace = mapa(faces.get(0).get("image_uris"));
                if (p.imagemNormal == null) p.imagemNormal = obterImagem(imagensFace, "normal");
                if (p.imagemGrande == null) p.imagemGrande = obterImagem(imagensFace, "large");
            }
        }

        Map<String, Object> prices = mapa(json.get("prices"));
        p.precoUsd = decimal(texto(prices.get("usd")));
        p.foil = booleano(json.get("foil"));
        p.nonfoil = booleano(json.get("nonfoil"));
        p.promocional = booleano(json.get("promo"));
        p.layout = texto(json.get("layout"));
        return p;
    }

    private String obterImagem(Map<String, Object> imagens, String tamanho) {
        String valor = texto(imagens.get(tamanho));
        if (valor == null && "large".equals(tamanho)) valor = texto(imagens.get("normal"));
        return valor;
    }

    private String juntarCampo(List<Map<String, Object>> faces, String campo) {
        List<String> valores = new ArrayList<>();
        for (Map<String, Object> face : faces) {
            String valor = texto(face.get(campo));
            if (valor != null && !valor.isBlank()) valores.add(valor);
        }
        return valores.isEmpty() ? null : String.join(" // ", valores);
    }

    private String juntarStrings(Object valor, String separador) {
        if (!(valor instanceof List)) return null;
        List<String> itens = new ArrayList<>();
        for (Object item : (List<?>) valor) {
            String texto = texto(item);
            if (texto != null && !texto.isBlank()) itens.add(texto);
        }
        return itens.isEmpty() ? null : String.join(separador, itens);
    }

    private String normalizarCores(Object valor) {
        Set<String> encontradas = new HashSet<>();
        if (valor instanceof List) {
            for (Object item : (List<?>) valor) {
                String cor = texto(item);
                if (cor != null) encontradas.add(cor.toUpperCase(Locale.ROOT));
            }
        } else if (valor instanceof String) {
            for (char c : ((String) valor).toUpperCase(Locale.ROOT).toCharArray()) {
                encontradas.add(String.valueOf(c));
            }
        }

        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < ORDEM_CORES.length(); i++) {
            String cor = String.valueOf(ORDEM_CORES.charAt(i));
            if (encontradas.contains(cor)) resultado.append(cor);
        }
        return resultado.toString();
    }

    private Map<String, Object> mapa(Object valor) {
        if (valor instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> retorno = (Map<String, Object>) valor;
            return retorno;
        }
        return java.util.Collections.emptyMap();
    }

    private List<Map<String, Object>> listaDeObjetos(Object valor) {
        List<Map<String, Object>> retorno = new ArrayList<>();
        if (valor instanceof List) {
            for (Object item : (List<?>) valor) {
                if (item instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> itemMap = (Map<String, Object>) item;
                    retorno.add(itemMap);
                }
            }
        }
        return retorno;
    }

    private String valorMapa(Object valor, String chave) {
        return texto(mapa(valor).get(chave));
    }

    private String texto(Object valor) {
        return valor == null ? null : String.valueOf(valor);
    }

    private BigDecimal decimal(Object valor) {
        if (valor == null) return null;
        try {
            return new BigDecimal(String.valueOf(valor));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer inteiro(Object valor) {
        if (valor == null) return null;
        try {
            return new BigDecimal(String.valueOf(valor)).intValueExact();
        } catch (NumberFormatException | ArithmeticException ex) {
            return null;
        }
    }

    private boolean booleano(Object valor) {
        return Boolean.TRUE.equals(valor) || "true".equalsIgnoreCase(texto(valor));
    }

    private java.sql.Date data(Object valor) {
        String texto = texto(valor);
        if (texto == null || texto.isBlank()) return null;
        try {
            return java.sql.Date.valueOf(LocalDate.parse(texto));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private String normalizarNome(String nome) {
        return nome == null ? null : nome.trim().toLowerCase(Locale.ROOT);
    }

    private String mensagemProgresso(ScryfallImportacaoResultadoDTO resultado) {
        return String.format(
                Locale.ROOT,
                "%,d registros lidos | %,d cartas canonicas | %,d impressoes | %,d sem Oracle ID",
                resultado.getRegistrosLidos(),
                resultado.getCartasCanonicas(),
                resultado.getImpressoes(),
                resultado.getRegistrosSemOracleId());
    }
}

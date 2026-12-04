package br.com.mtgmanager.importacao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * DAO da importacao Scryfall.
 * Todas as operacoes de escrita usam JDBC batch para reduzir round-trips ate o Azure SQL.
 */
final class ScryfallImportacaoDAO implements AutoCloseable {
    private final Connection conexao;
    private final PreparedStatement mergeCarta;
    private final PreparedStatement atualizarCartaLegada;
    private final PreparedStatement mergeLegalidade;
    private final PreparedStatement mergeFace;
    private final PreparedStatement mergeImpressao;

    private int qtdCartas;
    private int qtdCartasLegadas;
    private int qtdLegalidades;
    private int qtdFaces;
    private int qtdImpressoes;

    ScryfallImportacaoDAO(Connection conexao) throws SQLException {
        this.conexao = conexao;

        mergeCarta = conexao.prepareStatement(
            "MERGE dbo.carta AS destino " +
            "USING (VALUES (CONVERT(uniqueidentifier, ?), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)) " +
            "AS origem(oracle_id, nome_ingles, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, " +
            "limite_copias, custo_mana, valor_mana, texto_regras, poder, resistencia, cores, palavras_chave, " +
            "edhrec_rank, game_changer, idioma_origem) " +
            "ON destino.oracle_id = origem.oracle_id " +
            "WHEN MATCHED THEN UPDATE SET nome_ingles=origem.nome_ingles, tipo_carta=origem.tipo_carta, " +
            "identidade_cor=origem.identidade_cor, terreno_basico=origem.terreno_basico, " +
            "pode_ser_comandante=origem.pode_ser_comandante, limite_copias=origem.limite_copias, " +
            "custo_mana=origem.custo_mana, valor_mana=origem.valor_mana, texto_regras=origem.texto_regras, " +
            "poder=origem.poder, resistencia=origem.resistencia, cores=origem.cores, " +
            "palavras_chave=origem.palavras_chave, edhrec_rank=origem.edhrec_rank, " +
            "game_changer=origem.game_changer, idioma_origem=origem.idioma_origem " +
            "WHEN NOT MATCHED THEN INSERT (nome_ingles, tipo_carta, identidade_cor, terreno_basico, " +
            "pode_ser_comandante, limite_copias, oracle_id, custo_mana, valor_mana, texto_regras, poder, " +
            "resistencia, cores, palavras_chave, edhrec_rank, game_changer, idioma_origem) " +
            "VALUES (origem.nome_ingles, origem.tipo_carta, origem.identidade_cor, origem.terreno_basico, " +
            "origem.pode_ser_comandante, origem.limite_copias, origem.oracle_id, origem.custo_mana, " +
            "origem.valor_mana, origem.texto_regras, origem.poder, origem.resistencia, origem.cores, " +
            "origem.palavras_chave, origem.edhrec_rank, origem.game_changer, origem.idioma_origem);"
        );

        atualizarCartaLegada = conexao.prepareStatement(
            "UPDATE dbo.carta SET nome_ingles=?, tipo_carta=?, identidade_cor=?, terreno_basico=?, " +
            "pode_ser_comandante=?, limite_copias=?, oracle_id=CONVERT(uniqueidentifier, ?), custo_mana=?, " +
            "valor_mana=?, texto_regras=?, poder=?, resistencia=?, cores=?, palavras_chave=?, edhrec_rank=?, " +
            "game_changer=?, idioma_origem=? WHERE id=? AND oracle_id IS NULL"
        );

        mergeLegalidade = conexao.prepareStatement(
            "MERGE dbo.carta_legalidade AS destino " +
            "USING (VALUES (?, ?, ?)) AS origem(carta_id, formato_codigo, status) " +
            "ON destino.carta_id=origem.carta_id AND destino.formato_codigo=origem.formato_codigo " +
            "WHEN MATCHED THEN UPDATE SET status=origem.status " +
            "WHEN NOT MATCHED THEN INSERT (carta_id, formato_codigo, status) " +
            "VALUES (origem.carta_id, origem.formato_codigo, origem.status);"
        );

        mergeFace = conexao.prepareStatement(
            "MERGE dbo.carta_face AS destino " +
            "USING (VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)) " +
            "AS origem(carta_id, ordem, nome, custo_mana, tipo_carta, texto_regras, poder, resistencia, imagem_normal) " +
            "ON destino.carta_id=origem.carta_id AND destino.ordem=origem.ordem " +
            "WHEN MATCHED THEN UPDATE SET nome=origem.nome, custo_mana=origem.custo_mana, " +
            "tipo_carta=origem.tipo_carta, texto_regras=origem.texto_regras, poder=origem.poder, " +
            "resistencia=origem.resistencia, imagem_normal=origem.imagem_normal " +
            "WHEN NOT MATCHED THEN INSERT (carta_id, ordem, nome, custo_mana, tipo_carta, texto_regras, poder, resistencia, imagem_normal) " +
            "VALUES (origem.carta_id, origem.ordem, origem.nome, origem.custo_mana, origem.tipo_carta, " +
            "origem.texto_regras, origem.poder, origem.resistencia, origem.imagem_normal);"
        );

        mergeImpressao = conexao.prepareStatement(
            "MERGE dbo.carta_impressao AS destino " +
            "USING (VALUES (CONVERT(uniqueidentifier, ?), ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)) " +
            "AS origem(scryfall_id, carta_id, nome_scryfall, codigo_edicao, nome_edicao, tipo_edicao, " +
            "numero_coletor, raridade, idioma, nome_impresso, tipo_impresso, texto_impresso, data_lancamento, " +
            "imagem_normal, imagem_grande, preco_usd, foil, nonfoil, promocional, layout) " +
            "ON destino.scryfall_id=origem.scryfall_id " +
            "WHEN MATCHED THEN UPDATE SET carta_id=origem.carta_id, nome_scryfall=origem.nome_scryfall, " +
            "codigo_edicao=origem.codigo_edicao, nome_edicao=origem.nome_edicao, tipo_edicao=origem.tipo_edicao, " +
            "numero_coletor=origem.numero_coletor, raridade=origem.raridade, idioma=origem.idioma, " +
            "nome_impresso=origem.nome_impresso, tipo_impresso=origem.tipo_impresso, texto_impresso=origem.texto_impresso, " +
            "data_lancamento=origem.data_lancamento, imagem_normal=origem.imagem_normal, imagem_grande=origem.imagem_grande, " +
            "preco_usd=origem.preco_usd, foil=origem.foil, nonfoil=origem.nonfoil, promocional=origem.promocional, layout=origem.layout " +
            "WHEN NOT MATCHED THEN INSERT (scryfall_id, carta_id, nome_scryfall, codigo_edicao, nome_edicao, tipo_edicao, " +
            "numero_coletor, raridade, idioma, nome_impresso, tipo_impresso, texto_impresso, data_lancamento, " +
            "imagem_normal, imagem_grande, preco_usd, foil, nonfoil, promocional, layout) " +
            "VALUES (origem.scryfall_id, origem.carta_id, origem.nome_scryfall, origem.codigo_edicao, origem.nome_edicao, " +
            "origem.tipo_edicao, origem.numero_coletor, origem.raridade, origem.idioma, origem.nome_impresso, " +
            "origem.tipo_impresso, origem.texto_impresso, origem.data_lancamento, origem.imagem_normal, " +
            "origem.imagem_grande, origem.preco_usd, origem.foil, origem.nonfoil, origem.promocional, origem.layout);"
        );
    }

    CacheCartas carregarCache() throws SQLException {
        CacheCartas cache = new CacheCartas();
        String sql = "SELECT id, oracle_id, nome_ingles, idioma_origem FROM dbo.carta";

        try (PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet rs = comando.executeQuery()) {
            while (rs.next()) {
                String oracleId = rs.getString("oracle_id");
                String nome = rs.getString("nome_ingles");
                String idioma = rs.getString("idioma_origem");
                CartaExistente existente = new CartaExistente(rs.getLong("id"), oracleId, nome, idioma);

                if (oracleId != null) {
                    cache.porOracleId.put(oracleId.toLowerCase(Locale.ROOT), existente);
                } else if (nome != null) {
                    cache.legadasPorNome.putIfAbsent(nome.trim().toLowerCase(Locale.ROOT), existente);
                }
            }
        }
        return cache;
    }

    void adicionarCarta(ScryfallCartaDTO carta) throws SQLException {
        int i = 1;
        mergeCarta.setString(i++, carta.oracleId);
        mergeCarta.setString(i++, carta.nome);
        mergeCarta.setString(i++, carta.tipoCarta == null || carta.tipoCarta.isBlank() ? "Unknown" : carta.tipoCarta);
        mergeCarta.setString(i++, carta.identidadeCor == null ? "" : carta.identidadeCor);
        mergeCarta.setBoolean(i++, carta.terrenoBasico);
        mergeCarta.setBoolean(i++, carta.podeSerComandante);
        mergeCarta.setInt(i++, carta.limiteCopias);
        mergeCarta.setString(i++, carta.custoMana);
        if (carta.valorMana == null) mergeCarta.setNull(i++, Types.DECIMAL); else mergeCarta.setBigDecimal(i++, carta.valorMana);
        mergeCarta.setString(i++, carta.textoRegras);
        mergeCarta.setString(i++, carta.poder);
        mergeCarta.setString(i++, carta.resistencia);
        mergeCarta.setString(i++, carta.cores == null ? "" : carta.cores);
        mergeCarta.setString(i++, carta.palavrasChave);
        if (carta.edhrecRank == null) mergeCarta.setNull(i++, Types.INTEGER); else mergeCarta.setInt(i++, carta.edhrecRank);
        mergeCarta.setBoolean(i++, carta.gameChanger);
        mergeCarta.setString(i, carta.idiomaOrigem);
        mergeCarta.addBatch();
        qtdCartas++;
    }

    void atualizarCartaLegada(long id, ScryfallCartaDTO carta) throws SQLException {
        preencherCartaLegada(atualizarCartaLegada, carta, id);
        atualizarCartaLegada.addBatch();
        qtdCartasLegadas++;
    }

    private void preencherCartaLegada(PreparedStatement ps, ScryfallCartaDTO c, long id) throws SQLException {
        ps.setString(1, c.nome);
        ps.setString(2, c.tipoCarta == null || c.tipoCarta.isBlank() ? "Unknown" : c.tipoCarta);
        ps.setString(3, c.identidadeCor == null ? "" : c.identidadeCor);
        ps.setBoolean(4, c.terrenoBasico);
        ps.setBoolean(5, c.podeSerComandante);
        ps.setInt(6, c.limiteCopias);
        ps.setString(7, c.oracleId);
        ps.setString(8, c.custoMana);
        if (c.valorMana == null) ps.setNull(9, Types.DECIMAL); else ps.setBigDecimal(9, c.valorMana);
        ps.setString(10, c.textoRegras);
        ps.setString(11, c.poder);
        ps.setString(12, c.resistencia);
        ps.setString(13, c.cores == null ? "" : c.cores);
        ps.setString(14, c.palavrasChave);
        if (c.edhrecRank == null) ps.setNull(15, Types.INTEGER); else ps.setInt(15, c.edhrecRank);
        ps.setBoolean(16, c.gameChanger);
        ps.setString(17, c.idiomaOrigem);
        ps.setLong(18, id);
    }

    void adicionarLegalidade(long cartaId, String formato, String status) throws SQLException {
        mergeLegalidade.setLong(1, cartaId);
        mergeLegalidade.setString(2, formato);
        mergeLegalidade.setString(3, status);
        mergeLegalidade.addBatch();
        qtdLegalidades++;
    }

    void adicionarFace(long cartaId, ScryfallFaceDTO face) throws SQLException {
        mergeFace.setLong(1, cartaId);
        mergeFace.setInt(2, face.ordem);
        mergeFace.setString(3, face.nome);
        mergeFace.setString(4, face.custoMana);
        mergeFace.setString(5, face.tipoCarta);
        mergeFace.setString(6, face.textoRegras);
        mergeFace.setString(7, face.poder);
        mergeFace.setString(8, face.resistencia);
        mergeFace.setString(9, face.imagemNormal);
        mergeFace.addBatch();
        qtdFaces++;
    }

    void adicionarImpressao(Long cartaId, ScryfallImpressaoDTO p) throws SQLException {
        mergeImpressao.setString(1, p.scryfallId);
        if (cartaId == null) mergeImpressao.setNull(2, Types.BIGINT); else mergeImpressao.setLong(2, cartaId);
        mergeImpressao.setString(3, p.nome);
        mergeImpressao.setString(4, p.codigoEdicao);
        mergeImpressao.setString(5, p.nomeEdicao);
        mergeImpressao.setString(6, p.tipoEdicao);
        mergeImpressao.setString(7, p.numeroColetor);
        mergeImpressao.setString(8, p.raridade);
        mergeImpressao.setString(9, p.idioma);
        mergeImpressao.setString(10, p.nomeImpresso);
        mergeImpressao.setString(11, p.tipoImpresso);
        mergeImpressao.setString(12, p.textoImpresso);
        if (p.dataLancamento == null) mergeImpressao.setNull(13, Types.DATE);
        else mergeImpressao.setDate(13, p.dataLancamento);
        mergeImpressao.setString(14, p.imagemNormal);
        mergeImpressao.setString(15, p.imagemGrande);
        if (p.precoUsd == null) mergeImpressao.setNull(16, Types.DECIMAL);
        else mergeImpressao.setBigDecimal(16, p.precoUsd);
        mergeImpressao.setBoolean(17, p.foil);
        mergeImpressao.setBoolean(18, p.nonfoil);
        mergeImpressao.setBoolean(19, p.promocional);
        mergeImpressao.setString(20, p.layout);
        mergeImpressao.addBatch();
        qtdImpressoes++;
    }

    void executarLotes() throws SQLException {
        if (qtdCartas > 0) {
            mergeCarta.executeBatch();
            mergeCarta.clearBatch();
            qtdCartas = 0;
        }
        if (qtdCartasLegadas > 0) {
            atualizarCartaLegada.executeBatch();
            atualizarCartaLegada.clearBatch();
            qtdCartasLegadas = 0;
        }
        if (qtdLegalidades > 0) {
            mergeLegalidade.executeBatch();
            mergeLegalidade.clearBatch();
            qtdLegalidades = 0;
        }
        if (qtdFaces > 0) {
            mergeFace.executeBatch();
            mergeFace.clearBatch();
            qtdFaces = 0;
        }
        if (qtdImpressoes > 0) {
            mergeImpressao.executeBatch();
            mergeImpressao.clearBatch();
            qtdImpressoes = 0;
        }
    }

    @Override
    public void close() throws SQLException {
        SQLException erro = null;
        erro = fechar(mergeCarta, erro);
        erro = fechar(atualizarCartaLegada, erro);
        erro = fechar(mergeLegalidade, erro);
        erro = fechar(mergeFace, erro);
        erro = fechar(mergeImpressao, erro);
        if (erro != null) throw erro;
    }

    private SQLException fechar(PreparedStatement ps, SQLException erroAnterior) {
        if (ps == null) return erroAnterior;
        try {
            ps.close();
        } catch (SQLException ex) {
            if (erroAnterior == null) return ex;
            erroAnterior.addSuppressed(ex);
        }
        return erroAnterior;
    }

    static final class CacheCartas {
        final Map<String, CartaExistente> porOracleId = new HashMap<>();
        final Map<String, CartaExistente> legadasPorNome = new HashMap<>();
    }

    static final class CartaExistente {
        final long id;
        final String oracleId;
        final String nome;
        String idioma;

        CartaExistente(long id, String oracleId, String nome, String idioma) {
            this.id = id;
            this.oracleId = oracleId;
            this.nome = nome;
            this.idioma = idioma;
        }
    }
}

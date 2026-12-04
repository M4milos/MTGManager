package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashSet;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.DeckDAO;
import br.com.mtgmanager.dto.CartaOpcaoDTO;
import br.com.mtgmanager.dto.DeckCartaDTO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.JogadorDTO;

public class DeckDAOImpl implements DeckDAO {
    @Override public List<DeckDTO> listar() throws SQLException {
        String sql = "SELECT d.id,d.nome,d.jogador_id,j.nome jogador_nome,d.formato_id,f.nome formato_nome,"
                + "d.comandante_id,c.nome_ingles comandante_nome,d.data_criacao,d.ativo,"
                + "ISNULL(x.total,0) total, v.aprovado "
                + "FROM dbo.deck d JOIN dbo.jogador j ON j.id=d.jogador_id JOIN dbo.formato f ON f.id=d.formato_id "
                + "LEFT JOIN dbo.carta c ON c.id=d.comandante_id "
                + "OUTER APPLY (SELECT SUM(dc.quantidade) total FROM dbo.deck_carta dc WHERE dc.deck_id=d.id) x "
                + "OUTER APPLY (SELECT TOP 1 vd.aprovado FROM dbo.validacao_deck vd WHERE vd.deck_id=d.id ORDER BY vd.data_validacao DESC,vd.id DESC) v "
                + "WHERE d.ativo=1 ORDER BY d.data_criacao DESC";
        List<DeckDTO> lista = new ArrayList<>();
        try (Connection c=Conexao.obterConexao(); PreparedStatement ps=c.prepareStatement(sql); ResultSet rs=ps.executeQuery()) {
            while(rs.next()) {
                DeckDTO d=new DeckDTO(); d.setId(rs.getLong("id")); d.setNome(rs.getString("nome"));
                d.setJogadorId(rs.getLong("jogador_id")); d.setJogadorNome(rs.getString("jogador_nome"));
                d.setFormatoId(rs.getLong("formato_id")); d.setFormatoNome(rs.getString("formato_nome"));
                long cmd=rs.getLong("comandante_id"); if(!rs.wasNull()) d.setComandanteId(cmd);
                d.setComandanteNome(rs.getString("comandante_nome")); Timestamp ts=rs.getTimestamp("data_criacao"); if(ts!=null)d.setDataCriacao(ts.toLocalDateTime());
                d.setAtivo(rs.getBoolean("ativo")); d.setTotalCartas(rs.getInt("total")); Object ap=rs.getObject("aprovado"); if(ap!=null)d.setUltimaValidacaoAprovada(rs.getBoolean("aprovado"));
                lista.add(d);
            }
        }
        return lista;
    }
    @Override public List<JogadorDTO> listarJogadores() throws SQLException {
        List<JogadorDTO> l=new ArrayList<>();
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("SELECT id,nome,email FROM dbo.jogador ORDER BY nome");ResultSet rs=ps.executeQuery()){
            while(rs.next()){JogadorDTO d=new JogadorDTO();d.setId(rs.getLong(1));d.setNome(rs.getString(2));d.setEmail(rs.getString(3));l.add(d);}
        } return l;
    }
    @Override public List<FormatoDTO> listarFormatos() throws SQLException {
        List<FormatoDTO> l=new ArrayList<>();
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("SELECT id,nome,tamanho_minimo,tamanho_maximo,limite_copias,exige_comandante FROM dbo.formato WHERE ativo=1 ORDER BY nome");ResultSet rs=ps.executeQuery()){
            while(rs.next()){FormatoDTO d=new FormatoDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome"));d.setTamanhoMinimo(rs.getInt("tamanho_minimo"));d.setTamanhoMaximo(rs.getInt("tamanho_maximo"));d.setLimiteCopias(rs.getInt("limite_copias"));d.setExigeComandante(rs.getBoolean("exige_comandante"));l.add(d);}
        } return l;
    }
    @Override public List<CartaOpcaoDTO> buscarCartas(String termo,int limite) throws SQLException {
        String sql="SELECT TOP (?) id,nome_ingles,tipo_carta,identidade_cor,custo_mana,terreno_basico,pode_ser_comandante,limite_copias FROM dbo.carta WHERE nome_ingles LIKE ? ORDER BY nome_ingles";
        List<CartaOpcaoDTO> l=new ArrayList<>();
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setInt(1,Math.max(1,Math.min(limite,100)));ps.setString(2,"%"+(termo==null?"":termo.trim())+"%");
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){CartaOpcaoDTO d=new CartaOpcaoDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome_ingles"));d.setTipo(rs.getString("tipo_carta"));d.setIdentidadeCor(rs.getString("identidade_cor"));d.setCustoMana(rs.getString("custo_mana"));d.setTerrenoBasico(rs.getBoolean("terreno_basico"));d.setPodeSerComandante(rs.getBoolean("pode_ser_comandante"));d.setLimiteCopias(rs.getInt("limite_copias"));l.add(d);}}
        }return l;
    }
    @Override public List<CartaOpcaoDTO> buscarCartasPorNomes(List<String> nomes) throws SQLException {
        if (nomes == null || nomes.isEmpty()) return new ArrayList<>();
        List<String> limpos = new ArrayList<>(new LinkedHashSet<>(nomes));
        if (limpos.size() > 500) throw new SQLException("A lista possui nomes demais para uma única consulta.");
        StringBuilder placeholders = new StringBuilder();
        for (int i = 0; i < limpos.size(); i++) {
            if (i > 0) placeholders.append(',');
            placeholders.append('?');
        }
        String sql = "SELECT DISTINCT c.id,c.nome_ingles,COALESCE(ci.nome_impresso,c.nome_localizado) AS nome_localizado,"
                + "c.tipo_carta,c.identidade_cor,c.custo_mana,c.terreno_basico,c.pode_ser_comandante,c.limite_copias "
                + "FROM dbo.carta c LEFT JOIN dbo.carta_impressao ci ON ci.carta_id=c.id "
                + "AND LOWER(LTRIM(RTRIM(ci.nome_impresso))) IN (" + placeholders + ") "
                + "WHERE LOWER(LTRIM(RTRIM(c.nome_ingles))) IN (" + placeholders + ") "
                + "OR LOWER(LTRIM(RTRIM(c.nome_localizado))) IN (" + placeholders + ") "
                + "OR LOWER(LTRIM(RTRIM(ci.nome_impresso))) IN (" + placeholders + ") ORDER BY c.nome_ingles,c.id";
        List<CartaOpcaoDTO> lista = new ArrayList<>();
        try (Connection c = Conexao.obterConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            int index = 1;
            for (int repeat = 0; repeat < 4; repeat++) {
                for (String nome : limpos) ps.setString(index++, nome.trim().toLowerCase(java.util.Locale.ROOT));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CartaOpcaoDTO d = new CartaOpcaoDTO();
                    d.setId(rs.getLong("id"));
                    d.setNome(rs.getString("nome_ingles"));
                    d.setNomeLocalizado(rs.getString("nome_localizado"));
                    d.setTipo(rs.getString("tipo_carta"));
                    d.setIdentidadeCor(rs.getString("identidade_cor"));
                    d.setCustoMana(rs.getString("custo_mana"));
                    d.setTerrenoBasico(rs.getBoolean("terreno_basico"));
                    d.setPodeSerComandante(rs.getBoolean("pode_ser_comandante"));
                    d.setLimiteCopias(rs.getInt("limite_copias"));
                    lista.add(d);
                }
            }
        }
        return lista;
    }

    @Override public void inserir(DeckDTO d) throws SQLException {
        String sql="INSERT INTO dbo.deck(jogador_id,formato_id,comandante_id,nome) VALUES(?,?,?,?)";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            ps.setLong(1,d.getJogadorId());ps.setLong(2,d.getFormatoId());if(d.getComandanteId()==null)ps.setNull(3,java.sql.Types.BIGINT);else ps.setLong(3,d.getComandanteId());ps.setString(4,d.getNome().trim());ps.executeUpdate();
            try(ResultSet rs=ps.getGeneratedKeys()){if(rs.next())d.setId(rs.getLong(1));}
        }
    }
    @Override public void atualizar(DeckDTO d) throws SQLException {
        String sql="UPDATE dbo.deck SET jogador_id=?,formato_id=?,comandante_id=?,nome=? WHERE id=?";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setLong(1,d.getJogadorId());ps.setLong(2,d.getFormatoId());if(d.getComandanteId()==null)ps.setNull(3,java.sql.Types.BIGINT);else ps.setLong(3,d.getComandanteId());ps.setString(4,d.getNome().trim());ps.setLong(5,d.getId());if(ps.executeUpdate()==0)throw new SQLException("Deck não encontrado.");
        }
    }
    @Override public void excluir(long id) throws SQLException {try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("UPDATE dbo.deck SET ativo=0 WHERE id=?")){ps.setLong(1,id);if(ps.executeUpdate()==0)throw new SQLException("Deck não encontrado.");}}
    @Override public List<DeckCartaDTO> listarCartas(long deckId) throws SQLException {
        String sql="SELECT dc.carta_id,c.nome_ingles,c.tipo_carta,c.identidade_cor,c.terreno_basico,dc.quantidade FROM dbo.deck_carta dc JOIN dbo.carta c ON c.id=dc.carta_id WHERE dc.deck_id=? ORDER BY c.nome_ingles";
        List<DeckCartaDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,deckId);try(ResultSet rs=ps.executeQuery()){while(rs.next()){DeckCartaDTO d=new DeckCartaDTO();d.setCartaId(rs.getLong("carta_id"));d.setNomeCarta(rs.getString("nome_ingles"));d.setTipoCarta(rs.getString("tipo_carta"));d.setIdentidadeCor(rs.getString("identidade_cor"));d.setTerrenoBasico(rs.getBoolean("terreno_basico"));d.setQuantidade(rs.getInt("quantidade"));l.add(d);}}}return l;
    }
    @Override public void adicionarCarta(long deckId,long cartaId,int quantidade) throws SQLException {
        String sql="MERGE dbo.deck_carta AS alvo USING (SELECT ? deck_id, ? carta_id, ? quantidade) origem ON alvo.deck_id=origem.deck_id AND alvo.carta_id=origem.carta_id WHEN MATCHED THEN UPDATE SET quantidade=alvo.quantidade+origem.quantidade WHEN NOT MATCHED THEN INSERT(deck_id,carta_id,quantidade) VALUES(origem.deck_id,origem.carta_id,origem.quantidade);";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,deckId);ps.setLong(2,cartaId);ps.setInt(3,quantidade);ps.executeUpdate();}
    }
    @Override public void removerCarta(long deckId,long cartaId) throws SQLException {try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("DELETE FROM dbo.deck_carta WHERE deck_id=? AND carta_id=?")){ps.setLong(1,deckId);ps.setLong(2,cartaId);ps.executeUpdate();}}

    @Override public void substituirLista(long deckId, Long comandanteId, List<DeckCartaDTO> cartas) throws SQLException {
        String updateDeck = "UPDATE dbo.deck SET comandante_id=? WHERE id=? AND ativo=1";
        String deleteCards = "DELETE FROM dbo.deck_carta WHERE deck_id=?";
        String insertCard = "INSERT INTO dbo.deck_carta(deck_id,carta_id,quantidade) VALUES(?,?,?)";
        try (Connection c = Conexao.obterConexao()) {
            boolean oldAutoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(updateDeck)) {
                    ps.setLong(1, comandanteId);
                    ps.setLong(2, deckId);
                    if (ps.executeUpdate() == 0) throw new SQLException("Deck não encontrado ou inativo.");
                }
                try (PreparedStatement ps = c.prepareStatement(deleteCards)) {
                    ps.setLong(1, deckId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement(insertCard)) {
                    for (DeckCartaDTO carta : cartas) {
                        ps.setLong(1, deckId);
                        ps.setLong(2, carta.getCartaId());
                        ps.setInt(3, carta.getQuantidade());
                        ps.addBatch();
                    }
                    if (!cartas.isEmpty()) ps.executeBatch();
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                try { c.rollback(); } catch (SQLException rollbackError) { ex.addSuppressed(rollbackError); }
                if (ex instanceof SQLException sqlEx) throw sqlEx;
                throw ex;
            } finally {
                try { c.setAutoCommit(oldAutoCommit); } catch (SQLException ignored) { }
            }
        }
    }
}

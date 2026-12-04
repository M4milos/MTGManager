package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.TorneioDAO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.InscricaoDTO;
import br.com.mtgmanager.dto.JogadorDTO;
import br.com.mtgmanager.dto.PartidaDTO;
import br.com.mtgmanager.dto.PartidaParticipanteDTO;
import br.com.mtgmanager.dto.TorneioDTO;

public class TorneioDAOImpl implements TorneioDAO {
    @Override public List<TorneioDTO> listar() throws SQLException {
        String sql="SELECT t.id,t.formato_id,f.nome formato_nome,t.nome,t.data_inicio,t.data_fim,t.status,COUNT(i.id) inscritos "
                +"FROM dbo.torneio t JOIN dbo.formato f ON f.id=t.formato_id LEFT JOIN dbo.inscricao i ON i.torneio_id=t.id AND i.status='CONFIRMADA' "
                +"GROUP BY t.id,t.formato_id,f.nome,t.nome,t.data_inicio,t.data_fim,t.status ORDER BY t.data_inicio DESC,t.id DESC";
        List<TorneioDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()){
            while(rs.next()){TorneioDTO d=new TorneioDTO();d.setId(rs.getLong("id"));d.setFormatoId(rs.getLong("formato_id"));d.setFormatoNome(rs.getString("formato_nome"));d.setNome(rs.getString("nome"));Date di=rs.getDate("data_inicio");if(di!=null)d.setDataInicio(di.toLocalDate());Date df=rs.getDate("data_fim");if(df!=null)d.setDataFim(df.toLocalDate());d.setStatus(rs.getString("status"));d.setInscritos(rs.getInt("inscritos"));l.add(d);}
        }return l;
    }
    @Override public List<FormatoDTO> listarFormatos() throws SQLException {List<FormatoDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("SELECT id,nome,tamanho_minimo,tamanho_maximo,limite_copias,exige_comandante FROM dbo.formato WHERE ativo=1 ORDER BY nome");ResultSet rs=ps.executeQuery()){while(rs.next()){FormatoDTO d=new FormatoDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome"));d.setTamanhoMinimo(rs.getInt("tamanho_minimo"));d.setTamanhoMaximo(rs.getInt("tamanho_maximo"));d.setLimiteCopias(rs.getInt("limite_copias"));d.setExigeComandante(rs.getBoolean("exige_comandante"));l.add(d);}}return l;}
    @Override public List<JogadorDTO> listarJogadores() throws SQLException {List<JogadorDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("SELECT id,nome,email FROM dbo.jogador ORDER BY nome");ResultSet rs=ps.executeQuery()){while(rs.next()){JogadorDTO d=new JogadorDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome"));d.setEmail(rs.getString("email"));l.add(d);}}return l;}
    @Override public List<DeckDTO> listarDecksAprovados(long jogadorId,long formatoId)throws SQLException{
        String sql="SELECT d.id,d.nome,d.jogador_id,d.formato_id FROM dbo.deck d WHERE d.ativo=1 AND d.jogador_id=? AND d.formato_id=? AND EXISTS(SELECT 1 FROM dbo.validacao_deck v WHERE v.deck_id=d.id AND v.aprovado=1 AND v.id=(SELECT TOP 1 v2.id FROM dbo.validacao_deck v2 WHERE v2.deck_id=d.id ORDER BY v2.data_validacao DESC,v2.id DESC)) ORDER BY d.nome";
        List<DeckDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,jogadorId);ps.setLong(2,formatoId);try(ResultSet rs=ps.executeQuery()){while(rs.next()){DeckDTO d=new DeckDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome"));d.setJogadorId(rs.getLong("jogador_id"));d.setFormatoId(rs.getLong("formato_id"));l.add(d);}}}return l;
    }
    @Override public List<InscricaoDTO> listarInscricoes(long torneioId)throws SQLException{
        String sql="SELECT i.jogador_id,j.nome jogador_nome,i.deck_id,d.nome deck_nome,i.status FROM dbo.inscricao i JOIN dbo.jogador j ON j.id=i.jogador_id JOIN dbo.deck d ON d.id=i.deck_id WHERE i.torneio_id=? ORDER BY j.nome";
        List<InscricaoDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,torneioId);try(ResultSet rs=ps.executeQuery()){while(rs.next()){InscricaoDTO d=new InscricaoDTO();d.setJogadorId(rs.getLong("jogador_id"));d.setJogadorNome(rs.getString("jogador_nome"));d.setDeckId(rs.getLong("deck_id"));d.setDeckNome(rs.getString("deck_nome"));d.setStatus(rs.getString("status"));l.add(d);}}}return l;
    }
    @Override public void inserir(TorneioDTO d)throws SQLException{String sql="INSERT INTO dbo.torneio(formato_id,nome,data_inicio,data_fim,status) VALUES(?,?,?,?,N'PLANEJADO')";try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,d.getFormatoId());ps.setString(2,d.getNome().trim());ps.setDate(3,Date.valueOf(d.getDataInicio()));if(d.getDataFim()==null)ps.setNull(4,java.sql.Types.DATE);else ps.setDate(4,Date.valueOf(d.getDataFim()));ps.executeUpdate();}}
    @Override public void atualizarStatus(long id,String status)throws SQLException{String sql="UPDATE dbo.torneio SET status=?,data_fim=CASE WHEN ?=N'ENCERRADO' THEN COALESCE(data_fim,CONVERT(date,GETDATE())) ELSE data_fim END WHERE id=?";try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setString(1,status);ps.setString(2,status);ps.setLong(3,id);if(ps.executeUpdate()==0)throw new SQLException("Torneio não encontrado.");}}
    @Override public void inscrever(long torneioId,long jogadorId,long deckId)throws SQLException{
        String sql="INSERT INTO dbo.inscricao(torneio_id,jogador_id,deck_id) "
                +"SELECT t.id,?,d.id FROM dbo.torneio t JOIN dbo.deck d ON d.id=? "
                +"WHERE t.id=? AND t.status IN (N'PLANEJADO',N'EM_ANDAMENTO') AND d.ativo=1 AND d.jogador_id=? AND d.formato_id=t.formato_id "
                +"AND EXISTS(SELECT 1 FROM dbo.validacao_deck v WHERE v.deck_id=d.id AND v.aprovado=1 AND v.id=(SELECT TOP 1 v2.id FROM dbo.validacao_deck v2 WHERE v2.deck_id=d.id ORDER BY v2.data_validacao DESC,v2.id DESC))";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,jogadorId);ps.setLong(2,deckId);ps.setLong(3,torneioId);ps.setLong(4,jogadorId);if(ps.executeUpdate()==0)throw new SQLException("Inscrição não realizada. Verifique se o deck pertence ao jogador, usa o formato do torneio e possui validação aprovada mais recente.");}
    }
    @Override public void cancelarInscricao(long torneioId,long jogadorId)throws SQLException{try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement("UPDATE dbo.inscricao SET status=N'CANCELADA' WHERE torneio_id=? AND jogador_id=?")){ps.setLong(1,torneioId);ps.setLong(2,jogadorId);ps.executeUpdate();}}

    @Override public int gerarRodada(long torneioId) throws SQLException {
        try (Connection c = Conexao.obterConexao()) {
            c.setAutoCommit(false);
            try {
                String statusSql = "SELECT status FROM dbo.torneio WHERE id=?";
                try (PreparedStatement ps = c.prepareStatement(statusSql)) {
                    ps.setLong(1, torneioId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Torneio não encontrado.");
                        if (!"EM_ANDAMENTO".equals(rs.getString(1))) throw new SQLException("Inicie o torneio antes de gerar uma rodada.");
                    }
                }
                int numero;
                try (PreparedStatement ps = c.prepareStatement("SELECT ISNULL(MAX(numero),0)+1 FROM dbo.rodada WHERE torneio_id=?")) {
                    ps.setLong(1, torneioId); try (ResultSet rs = ps.executeQuery()) { rs.next(); numero = rs.getInt(1); }
                }
                List<Long> inscricoes = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement("SELECT id FROM dbo.inscricao WHERE torneio_id=? AND status=N'CONFIRMADA' ORDER BY id")) {
                    ps.setLong(1, torneioId); try (ResultSet rs = ps.executeQuery()) { while (rs.next()) inscricoes.add(rs.getLong(1)); }
                }
                if (inscricoes.size() < 2) throw new SQLException("São necessários pelo menos dois jogadores inscritos para gerar uma rodada.");
                long rodadaId;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.rodada(torneio_id,numero) OUTPUT INSERTED.id VALUES(?,?)")) {
                    ps.setLong(1, torneioId); ps.setInt(2, numero); try (ResultSet rs = ps.executeQuery()) { rs.next(); rodadaId = rs.getLong(1); }
                }
                int mesas = (int) Math.ceil(inscricoes.size() / 4.0);
                List<List<Long>> grupos = new ArrayList<>();
                for (int i = 0; i < mesas; i++) grupos.add(new ArrayList<>());
                for (int i = 0; i < inscricoes.size(); i++) grupos.get(i % mesas).add(inscricoes.get(i));
                for (int i = 0; i < grupos.size(); i++) {
                    long partidaId;
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.partida(rodada_id,mesa,data_hora) OUTPUT INSERTED.id VALUES(?,?,NULL)")) {
                        ps.setLong(1, rodadaId); ps.setInt(2, i + 1); try (ResultSet rs = ps.executeQuery()) { rs.next(); partidaId = rs.getLong(1); }
                    }
                    try (PreparedStatement ps = c.prepareStatement("INSERT INTO dbo.partida_participante(partida_id,inscricao_id) VALUES(?,?)")) {
                        for (Long inscricaoId : grupos.get(i)) { ps.setLong(1, partidaId); ps.setLong(2, inscricaoId); ps.addBatch(); }
                        ps.executeBatch();
                    }
                }
                c.commit(); return numero;
            } catch (SQLException ex) { c.rollback(); throw ex; }
            finally { c.setAutoCommit(true); }
        }
    }

    @Override public List<PartidaDTO> listarPartidas(long torneioId) throws SQLException {
        String sql = "SELECT p.id partida_id,r.numero rodada,p.mesa,pp.inscricao_id,j.nome jogador_nome,pp.pontos,pp.colocacao,pp.venceu "
                + "FROM dbo.rodada r JOIN dbo.partida p ON p.rodada_id=r.id "
                + "JOIN dbo.partida_participante pp ON pp.partida_id=p.id "
                + "JOIN dbo.inscricao i ON i.id=pp.inscricao_id JOIN dbo.jogador j ON j.id=i.jogador_id "
                + "WHERE r.torneio_id=? ORDER BY r.numero,p.mesa,j.nome";
        Map<Long, PartidaDTO> partidas = new LinkedHashMap<>();
        try (Connection c=Conexao.obterConexao(); PreparedStatement ps=c.prepareStatement(sql)) {
            ps.setLong(1,torneioId);
            try(ResultSet rs=ps.executeQuery()) { while(rs.next()) {
                long id=rs.getLong("partida_id");
                PartidaDTO p=partidas.get(id);
                if(p==null){p=new PartidaDTO();p.setId(id);p.setRodada(rs.getInt("rodada"));p.setMesa(rs.getInt("mesa"));partidas.put(id,p);}
                PartidaParticipanteDTO pp=new PartidaParticipanteDTO();pp.setInscricaoId(rs.getLong("inscricao_id"));pp.setJogadorNome(rs.getString("jogador_nome"));pp.setPontos(rs.getDouble("pontos"));int colocacao=rs.getInt("colocacao");if(!rs.wasNull())pp.setColocacao(colocacao);pp.setVenceu(rs.getBoolean("venceu"));p.getParticipantes().add(pp);
            }}
        }
        return new ArrayList<>(partidas.values());
    }

    @Override public void registrarVencedor(long partidaId,long inscricaoId) throws SQLException {
        try(Connection c=Conexao.obterConexao()) {
            c.setAutoCommit(false);
            try {
                String existe="SELECT 1 FROM dbo.partida_participante WHERE partida_id=? AND inscricao_id=?";
                try(PreparedStatement ps=c.prepareStatement(existe)){ps.setLong(1,partidaId);ps.setLong(2,inscricaoId);try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("O jogador selecionado não pertence a esta partida.");}}
                String update="UPDATE dbo.partida_participante SET venceu=CASE WHEN inscricao_id=? THEN 1 ELSE 0 END, "
                        +"colocacao=CASE WHEN inscricao_id=? THEN 1 ELSE 2 END, pontos=CASE WHEN inscricao_id=? THEN 3 ELSE 1 END WHERE partida_id=?";
                try(PreparedStatement ps=c.prepareStatement(update)){ps.setLong(1,inscricaoId);ps.setLong(2,inscricaoId);ps.setLong(3,inscricaoId);ps.setLong(4,partidaId);ps.executeUpdate();}
                try(PreparedStatement ps=c.prepareStatement("UPDATE dbo.partida SET data_hora=SYSDATETIME() WHERE id=?")){ps.setLong(1,partidaId);ps.executeUpdate();}
                c.commit();
            } catch(SQLException ex){c.rollback();throw ex;} finally{c.setAutoCommit(true);}
        }
    }
}

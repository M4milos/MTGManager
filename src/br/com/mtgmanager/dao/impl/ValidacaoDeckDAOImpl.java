package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.ValidacaoDeckDAO;
import br.com.mtgmanager.dto.DeckValidacaoDTO;
import br.com.mtgmanager.dto.ErroValidacaoDTO;
import br.com.mtgmanager.dto.ItemDeckValidacaoDTO;

public class ValidacaoDeckDAOImpl implements ValidacaoDeckDAO {
    @Override public DeckValidacaoDTO buscarDeck(long deckId) throws SQLException {
        String sql="SELECT d.id,d.nome,f.id formato_id,f.nome formato_nome,f.tamanho_minimo,f.tamanho_maximo,f.limite_copias,f.exige_comandante,"
                +"d.comandante_id,cmd.nome_ingles comandante_nome,cmd.identidade_cor comandante_identidade,CASE WHEN cmd.pode_ser_comandante=1 OR cmd.tipo_carta LIKE N'%Legendary Creature%' OR cmd.texto_regras LIKE N'%can be your commander%' THEN 1 ELSE 0 END pode_ser_comandante "
                +"FROM dbo.deck d JOIN dbo.formato f ON f.id=d.formato_id LEFT JOIN dbo.carta cmd ON cmd.id=d.comandante_id "
                +"WHERE d.id=? AND d.ativo=1";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,deckId);try(ResultSet rs=ps.executeQuery()){
            if(!rs.next())throw new SQLException("Deck não encontrado ou inativo.");
            DeckValidacaoDTO d=new DeckValidacaoDTO();d.setId(rs.getLong("id"));d.setNome(rs.getString("nome"));d.setFormatoId(rs.getLong("formato_id"));d.setFormatoNome(rs.getString("formato_nome"));
            d.setTamanhoMinimo(rs.getInt("tamanho_minimo"));d.setTamanhoMaximo(rs.getInt("tamanho_maximo"));d.setLimiteCopias(rs.getInt("limite_copias"));d.setExigeComandante(rs.getBoolean("exige_comandante"));
            long cmd=rs.getLong("comandante_id");if(!rs.wasNull())d.setComandanteId(cmd);d.setComandanteNome(rs.getString("comandante_nome"));d.setComandanteIdentidade(rs.getString("comandante_identidade"));d.setComandantePodeSer(rs.getBoolean("pode_ser_comandante"));return d;
        }}
    }
    @Override public List<ItemDeckValidacaoDTO> buscarItens(long deckId,String formatoCodigo)throws SQLException{
        String sql="SELECT dc.carta_id,c.nome_ingles,c.identidade_cor,c.terreno_basico,c.limite_copias,dc.quantidade,cl.status,"
                +"CASE WHEN cb.carta_id IS NULL THEN 0 ELSE 1 END banida "
                +"FROM dbo.deck_carta dc JOIN dbo.carta c ON c.id=dc.carta_id "
                +"LEFT JOIN dbo.carta_legalidade cl ON cl.carta_id=c.id AND cl.formato_codigo=? "
                +"LEFT JOIN dbo.carta_banida cb ON cb.carta_id=c.id AND cb.formato_id=(SELECT TOP 1 id FROM dbo.formato WHERE LOWER(nome)=?) "
                +"WHERE dc.deck_id=? ORDER BY c.nome_ingles";
        List<ItemDeckValidacaoDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){
            ps.setString(1,formatoCodigo);ps.setString(2,formatoCodigo);ps.setLong(3,deckId);
            try(ResultSet rs=ps.executeQuery()){while(rs.next()){ItemDeckValidacaoDTO d=new ItemDeckValidacaoDTO();d.setCartaId(rs.getLong("carta_id"));d.setNome(rs.getString("nome_ingles"));d.setIdentidadeCor(rs.getString("identidade_cor"));d.setTerrenoBasico(rs.getBoolean("terreno_basico"));d.setLimiteCopias(rs.getInt("limite_copias"));d.setQuantidade(rs.getInt("quantidade"));d.setLegalidade(rs.getString("status"));d.setBanida(rs.getBoolean("banida"));l.add(d);}}
        }return l;
    }
    @Override public String buscarLegalidade(long cartaId,String formatoCodigo)throws SQLException{
        String sql="SELECT status FROM dbo.carta_legalidade WHERE carta_id=? AND formato_codigo=?";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,cartaId);ps.setString(2,formatoCodigo);try(ResultSet rs=ps.executeQuery()){return rs.next()?rs.getString(1):null;}}
    }
    @Override public boolean estaBanida(long formatoId,long cartaId)throws SQLException{
        String sql="SELECT 1 FROM dbo.carta_banida WHERE formato_id=? AND carta_id=?";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql)){ps.setLong(1,formatoId);ps.setLong(2,cartaId);try(ResultSet rs=ps.executeQuery()){return rs.next();}}
    }
    @Override public long salvarResultado(long deckId,boolean aprovado,int totalCartas,String resumo,List<ErroValidacaoDTO> erros)throws SQLException{
        String insert="INSERT INTO dbo.validacao_deck(deck_id,aprovado,total_cartas,resumo) OUTPUT INSERTED.id VALUES(?,?,?,?)";
        try(Connection c=Conexao.obterConexao()){
            c.setAutoCommit(false);
            try(PreparedStatement ps=c.prepareStatement(insert)){ps.setLong(1,deckId);ps.setBoolean(2,aprovado);ps.setInt(3,totalCartas);ps.setString(4,resumo);long id;try(ResultSet rs=ps.executeQuery()){if(!rs.next())throw new SQLException("Não foi possível criar o histórico de validação.");id=rs.getLong(1);}
                String sql="INSERT INTO dbo.erro_validacao(validacao_id,carta_id,regra,descricao) VALUES(?,?,?,?)";
                try(PreparedStatement pe=c.prepareStatement(sql)){for(ErroValidacaoDTO e:erros){pe.setLong(1,id);if(e.getCartaId()==null)pe.setNull(2,java.sql.Types.BIGINT);else pe.setLong(2,e.getCartaId());pe.setString(3,e.getRegra());pe.setString(4,e.getDescricao());pe.addBatch();}pe.executeBatch();}
                c.commit();return id;
            }catch(SQLException ex){c.rollback();throw ex;}finally{c.setAutoCommit(true);}
        }
    }
}

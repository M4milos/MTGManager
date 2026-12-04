package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.RelatorioDAO;
import br.com.mtgmanager.dto.IndicadoresDTO;
import br.com.mtgmanager.dto.RelatorioItemDTO;
import br.com.mtgmanager.dto.RelatorioJogadorDTO;

public class RelatorioDAOImpl implements RelatorioDAO {
    @Override public IndicadoresDTO indicadores() throws SQLException {
        String sql="SELECT (SELECT COUNT(*) FROM dbo.jogador) jogadores,"
                +"(SELECT COUNT(*) FROM dbo.deck WHERE ativo=1) decks,"
                +"(SELECT COUNT(*) FROM dbo.carta) cartas,"
                +"(SELECT COUNT(*) FROM dbo.torneio WHERE status IN (N'PLANEJADO',N'EM_ANDAMENTO')) torneios_ativos,"
                +"(SELECT COUNT(*) FROM (SELECT deck_id,aprovado,ROW_NUMBER() OVER(PARTITION BY deck_id ORDER BY data_validacao DESC,id DESC) rn FROM dbo.validacao_deck) v WHERE rn=1 AND aprovado=1) decks_aprovados";
        try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()){if(rs.next()){IndicadoresDTO d=new IndicadoresDTO();d.setJogadores(rs.getLong("jogadores"));d.setDecks(rs.getLong("decks"));d.setCartas(rs.getLong("cartas"));d.setTorneiosAtivos(rs.getLong("torneios_ativos"));d.setDecksAprovados(rs.getLong("decks_aprovados"));return d;}}return new IndicadoresDTO();
    }
    @Override public List<RelatorioJogadorDTO> rankingJogadores()throws SQLException{
        String sql="SELECT TOP 10 j.nome,COUNT(pp.partida_id) partidas,SUM(CASE WHEN pp.venceu=1 THEN 1 ELSE 0 END) vitorias,CAST(ISNULL(SUM(pp.pontos),0) AS FLOAT) pontos "
                +"FROM dbo.jogador j JOIN dbo.inscricao i ON i.jogador_id=j.id JOIN dbo.partida_participante pp ON pp.inscricao_id=i.id "
                +"GROUP BY j.id,j.nome ORDER BY pontos DESC,vitorias DESC,partidas DESC,j.nome";
        List<RelatorioJogadorDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next()){RelatorioJogadorDTO d=new RelatorioJogadorDTO();d.setJogador(rs.getString("nome"));d.setPartidas(rs.getInt("partidas"));d.setVitorias(rs.getInt("vitorias"));d.setPontos(rs.getDouble("pontos"));l.add(d);}}return l;
    }
    @Override public List<RelatorioItemDTO> comandantesPopulares()throws SQLException{
        String sql="SELECT TOP 10 c.nome_ingles,c.identidade_cor,COUNT(*) quantidade FROM dbo.deck d JOIN dbo.formato f ON f.id=d.formato_id JOIN dbo.carta c ON c.id=d.comandante_id WHERE d.ativo=1 AND f.exige_comandante=1 GROUP BY c.id,c.nome_ingles,c.identidade_cor ORDER BY COUNT(*) DESC,c.nome_ingles";
        List<RelatorioItemDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next()){RelatorioItemDTO d=new RelatorioItemDTO();d.setTitulo(rs.getString("nome_ingles"));d.setDetalhe(rs.getString("identidade_cor"));d.setQuantidade(rs.getLong("quantidade"));l.add(d);}}return l;
    }
    @Override public List<RelatorioItemDTO> validacoes()throws SQLException{
        String sql="SELECT CASE WHEN aprovado=1 THEN N'Aprovados' ELSE N'Reprovados' END titulo,COUNT(*) quantidade FROM (SELECT aprovado,ROW_NUMBER() OVER(PARTITION BY deck_id ORDER BY data_validacao DESC,id DESC) rn FROM dbo.validacao_deck) x WHERE rn=1 GROUP BY aprovado ORDER BY aprovado DESC";
        List<RelatorioItemDTO> l=new ArrayList<>();try(Connection c=Conexao.obterConexao();PreparedStatement ps=c.prepareStatement(sql);ResultSet rs=ps.executeQuery()){while(rs.next()){RelatorioItemDTO d=new RelatorioItemDTO();d.setTitulo(rs.getString("titulo"));d.setQuantidade(rs.getLong("quantidade"));l.add(d);}}return l;
    }
}

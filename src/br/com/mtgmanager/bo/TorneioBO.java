package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import br.com.mtgmanager.dao.TorneioDAO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.InscricaoDTO;
import br.com.mtgmanager.dto.JogadorDTO;
import br.com.mtgmanager.dto.PartidaDTO;
import br.com.mtgmanager.dto.TorneioDTO;

public class TorneioBO {
    private static final Set<String> STATUS=Set.of("PLANEJADO","EM_ANDAMENTO","ENCERRADO","CANCELADO");
    private final TorneioDAO dao;
    public TorneioBO(TorneioDAO dao){this.dao=dao;}
    public List<TorneioDTO> listar()throws SQLException{return dao.listar();}
    public List<FormatoDTO> listarFormatos()throws SQLException{return dao.listarFormatos();}
    public List<JogadorDTO> listarJogadores()throws SQLException{return dao.listarJogadores();}
    public List<DeckDTO> listarDecksAprovados(long jogador,long formato)throws SQLException{return dao.listarDecksAprovados(jogador,formato);}
    public List<InscricaoDTO> listarInscricoes(long torneio)throws SQLException{return dao.listarInscricoes(torneio);}
    public void salvar(TorneioDTO t)throws SQLException{if(t==null||t.getNome()==null||t.getNome().isBlank())throw new IllegalArgumentException("Informe o nome do torneio.");if(t.getFormatoId()<=0)throw new IllegalArgumentException("Selecione o formato.");if(t.getDataInicio()==null)throw new IllegalArgumentException("Informe a data de início.");if(t.getDataFim()!=null&&t.getDataFim().isBefore(t.getDataInicio()))throw new IllegalArgumentException("A data final não pode ser anterior à inicial.");dao.inserir(t);}
    public void alterarStatus(long id,String status)throws SQLException{if(!STATUS.contains(status))throw new IllegalArgumentException("Status de torneio inválido.");dao.atualizarStatus(id,status);}
    public void inscrever(long torneio,long jogador,long deck)throws SQLException{if(torneio<=0||jogador<=0||deck<=0)throw new IllegalArgumentException("Selecione torneio, jogador e deck.");dao.inscrever(torneio,jogador,deck);}
    public void cancelarInscricao(long torneio,long jogador)throws SQLException{dao.cancelarInscricao(torneio,jogador);}
    public int gerarRodada(long torneio)throws SQLException{return dao.gerarRodada(torneio);}
    public List<PartidaDTO> listarPartidas(long torneio)throws SQLException{return dao.listarPartidas(torneio);}
    public void registrarVencedor(long partida,long inscricao)throws SQLException{if(partida<=0||inscricao<=0)throw new IllegalArgumentException("Selecione a partida e o vencedor.");dao.registrarVencedor(partida,inscricao);}
}

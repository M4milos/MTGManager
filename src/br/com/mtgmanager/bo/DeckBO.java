package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dao.DeckDAO;
import br.com.mtgmanager.dto.CartaOpcaoDTO;
import br.com.mtgmanager.dto.DeckCartaDTO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.JogadorDTO;

public class DeckBO {
    private final DeckDAO dao;
    public DeckBO(DeckDAO dao){this.dao=dao;}
    public List<DeckDTO> listar() throws SQLException{return dao.listar();}
    public List<JogadorDTO> listarJogadores() throws SQLException{return dao.listarJogadores();}
    public List<FormatoDTO> listarFormatos() throws SQLException{return dao.listarFormatos();}
    public List<CartaOpcaoDTO> buscarCartas(String termo,int limite) throws SQLException{return dao.buscarCartas(termo,limite);}
    public List<CartaOpcaoDTO> buscarCartasPorNomes(List<String> nomes) throws SQLException { return dao.buscarCartasPorNomes(nomes); }
    public List<DeckCartaDTO> listarCartas(long id)throws SQLException{return dao.listarCartas(id);}
    public void salvar(DeckDTO d)throws SQLException{
        if(d==null||d.getNome()==null||d.getNome().isBlank())throw new IllegalArgumentException("Informe o nome do deck.");
        if(d.getJogadorId()<=0)throw new IllegalArgumentException("Selecione o jogador.");
        if(d.getFormatoId()<=0)throw new IllegalArgumentException("Selecione o formato.");
        d.setNome(d.getNome().trim());if(d.getId()>0)dao.atualizar(d);else dao.inserir(d);
    }
    public void excluir(long id)throws SQLException{if(id<=0)throw new IllegalArgumentException("Deck inválido.");dao.excluir(id);}
    public void adicionarCarta(long deckId,long cartaId,int quantidade)throws SQLException{
        if(deckId<=0||cartaId<=0)throw new IllegalArgumentException("Selecione um deck e uma carta.");
        if(quantidade<1||quantidade>99)throw new IllegalArgumentException("A quantidade deve estar entre 1 e 99.");
        dao.adicionarCarta(deckId,cartaId,quantidade);
    }
    public void removerCarta(long deckId,long cartaId)throws SQLException{dao.removerCarta(deckId,cartaId);}
    public void substituirLista(long deckId, Long comandanteId, List<DeckCartaDTO> cartas) throws SQLException {
        if (deckId <= 0) throw new IllegalArgumentException("Deck inválido.");
        if (comandanteId == null || comandanteId <= 0) throw new IllegalArgumentException("Selecione o comandante da lista.");
        if (cartas == null) throw new IllegalArgumentException("A lista de cartas não pode ser nula.");
        for (DeckCartaDTO carta : cartas) {
            if (carta.getCartaId() <= 0 || carta.getQuantidade() < 1 || carta.getQuantidade() > 99)
                throw new IllegalArgumentException("A lista contém uma carta ou quantidade inválida.");
        }
        dao.substituirLista(deckId, comandanteId, cartas);
    }
}

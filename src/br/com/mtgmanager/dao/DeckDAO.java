package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dto.CartaOpcaoDTO;
import br.com.mtgmanager.dto.DeckCartaDTO;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.JogadorDTO;

public interface DeckDAO {
    List<DeckDTO> listar() throws SQLException;
    List<JogadorDTO> listarJogadores() throws SQLException;
    List<FormatoDTO> listarFormatos() throws SQLException;
    List<CartaOpcaoDTO> buscarCartas(String termo, int limite) throws SQLException;
    List<CartaOpcaoDTO> buscarCartasPorNomes(List<String> nomes) throws SQLException;
    void inserir(DeckDTO deck) throws SQLException;
    void atualizar(DeckDTO deck) throws SQLException;
    void excluir(long id) throws SQLException;
    List<DeckCartaDTO> listarCartas(long deckId) throws SQLException;
    void adicionarCarta(long deckId, long cartaId, int quantidade) throws SQLException;
    void removerCarta(long deckId, long cartaId) throws SQLException;
    void substituirLista(long deckId, Long comandanteId, List<DeckCartaDTO> cartas) throws SQLException;
}

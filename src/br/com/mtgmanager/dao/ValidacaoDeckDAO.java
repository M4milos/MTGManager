package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dto.DeckValidacaoDTO;
import br.com.mtgmanager.dto.ErroValidacaoDTO;
import br.com.mtgmanager.dto.ItemDeckValidacaoDTO;

public interface ValidacaoDeckDAO {
    DeckValidacaoDTO buscarDeck(long deckId) throws SQLException;
    List<ItemDeckValidacaoDTO> buscarItens(long deckId, String formatoCodigo) throws SQLException;
    String buscarLegalidade(long cartaId, String formatoCodigo) throws SQLException;
    boolean estaBanida(long formatoId, long cartaId) throws SQLException;
    long salvarResultado(long deckId, boolean aprovado, int totalCartas, String resumo, List<ErroValidacaoDTO> erros) throws SQLException;
}

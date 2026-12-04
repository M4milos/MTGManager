package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dto.DeckDTO;
import br.com.mtgmanager.dto.FormatoDTO;
import br.com.mtgmanager.dto.InscricaoDTO;
import br.com.mtgmanager.dto.JogadorDTO;
import br.com.mtgmanager.dto.PartidaDTO;
import br.com.mtgmanager.dto.TorneioDTO;

public interface TorneioDAO {
    List<TorneioDTO> listar() throws SQLException;
    List<FormatoDTO> listarFormatos() throws SQLException;
    List<JogadorDTO> listarJogadores() throws SQLException;
    List<DeckDTO> listarDecksAprovados(long jogadorId, long formatoId) throws SQLException;
    List<InscricaoDTO> listarInscricoes(long torneioId) throws SQLException;
    void inserir(TorneioDTO torneio) throws SQLException;
    void atualizarStatus(long torneioId, String status) throws SQLException;
    void inscrever(long torneioId, long jogadorId, long deckId) throws SQLException;
    void cancelarInscricao(long torneioId, long jogadorId) throws SQLException;
    int gerarRodada(long torneioId) throws SQLException;
    List<PartidaDTO> listarPartidas(long torneioId) throws SQLException;
    void registrarVencedor(long partidaId, long inscricaoId) throws SQLException;
}

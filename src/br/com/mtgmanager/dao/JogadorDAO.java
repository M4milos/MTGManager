package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dto.JogadorDTO;

public interface JogadorDAO {
    List<JogadorDTO> listar(String filtro) throws SQLException;
    void inserir(JogadorDTO jogador) throws SQLException;
    void atualizar(JogadorDTO jogador) throws SQLException;
    void excluir(long id) throws SQLException;
}

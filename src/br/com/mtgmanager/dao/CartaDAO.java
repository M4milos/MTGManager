package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import br.com.mtgmanager.dto.CartaDTO;

public interface CartaDAO {
    Optional<CartaDTO> buscarPorNome(String nome) throws SQLException;
    List<CartaDTO> listarTodos() throws SQLException;
    List<CartaDTO> pesquisarPaginado(String termo, int pagina, int tamanhoPagina) throws SQLException;
    int contar(String termo) throws SQLException;
    List<CartaDTO> listarRecentes(int limite) throws SQLException;
    void inserir(CartaDTO carta) throws SQLException;
    void atualizar(CartaDTO carta) throws SQLException;
    void excluir(long id) throws SQLException;
}

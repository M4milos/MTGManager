package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.CartaDAO;
import br.com.mtgmanager.dto.CartaDTO;

public class CartaDAOImpl implements CartaDAO {
    private static final String COLUNAS = "id, nome_ingles, nome_localizado, tipo_carta, "
            + "identidade_cor, terreno_basico, pode_ser_comandante, limite_copias";

    @Override
    public Optional<CartaDTO> buscarPorNome(String nome) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM dbo.carta WHERE nome_ingles = ?";

        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, nome);
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) return Optional.of(mapear(resultado));
            }
        }
        return Optional.empty();
    }

    @Override
    public List<CartaDTO> listarTodos() throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM dbo.carta ORDER BY nome_ingles";
        List<CartaDTO> cartas = new ArrayList<>();

        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql);
             ResultSet resultado = comando.executeQuery()) {
            while (resultado.next()) cartas.add(mapear(resultado));
        }
        return cartas;
    }

    @Override
    public List<CartaDTO> pesquisarPaginado(String termo, int pagina, int tamanhoPagina) throws SQLException {
        String filtro = termo == null || termo.isBlank() ? null : "%" + termo.trim() + "%";
        String sql = "SELECT " + COLUNAS + " FROM dbo.carta "
                + "WHERE (? IS NULL OR nome_ingles LIKE ? OR nome_localizado LIKE ? "
                + "OR tipo_carta LIKE ? OR identidade_cor LIKE ?) "
                + "ORDER BY nome_ingles, id OFFSET ? ROWS FETCH NEXT ? ROWS ONLY";
        List<CartaDTO> cartas = new ArrayList<>();
        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setString(1, filtro);
            comando.setString(2, filtro);
            comando.setString(3, filtro);
            comando.setString(4, filtro);
            comando.setString(5, filtro);
            comando.setInt(6, Math.max(0, pagina) * Math.max(1, Math.min(tamanhoPagina, 200)));
            comando.setInt(7, Math.max(1, Math.min(tamanhoPagina, 200)));
            try (ResultSet resultado = comando.executeQuery()) {
                while (resultado.next()) cartas.add(mapear(resultado));
            }
        }
        return cartas;
    }

    @Override
    public int contar(String termo) throws SQLException {
        String filtro = termo == null || termo.isBlank() ? null : "%" + termo.trim() + "%";
        String sql = "SELECT COUNT(*) FROM dbo.carta WHERE (? IS NULL OR nome_ingles LIKE ? "
                + "OR nome_localizado LIKE ? OR tipo_carta LIKE ? OR identidade_cor LIKE ?)";
        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            for (int i = 1; i <= 5; i++) comando.setString(i, filtro);
            try (ResultSet resultado = comando.executeQuery()) {
                return resultado.next() ? resultado.getInt(1) : 0;
            }
        }
    }

    @Override
    public List<CartaDTO> listarRecentes(int limite) throws SQLException {
        String sql = "SELECT TOP (?) " + COLUNAS + " FROM dbo.carta ORDER BY id DESC";
        List<CartaDTO> cartas = new ArrayList<>();
        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setInt(1, Math.max(1, Math.min(limite, 50)));
            try (ResultSet resultado = comando.executeQuery()) {
                while (resultado.next()) cartas.add(mapear(resultado));
            }
        }
        return cartas;
    }

    @Override
    public void inserir(CartaDTO carta) throws SQLException {
        String sql = "INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, "
                + "terreno_basico, pode_ser_comandante, limite_copias) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencherParametros(comando, carta);
            try (ResultSet resultado = comando.executeQuery()) {
                if (resultado.next()) carta.setId(resultado.getLong(1));
                else throw new SQLException("O SQL Server não retornou o ID da carta inserida.");
            }
        }
    }

    @Override
    public void atualizar(CartaDTO carta) throws SQLException {
        String sql = "UPDATE dbo.carta SET nome_ingles = ?, nome_localizado = ?, tipo_carta = ?, "
                + "identidade_cor = ?, terreno_basico = ?, pode_ser_comandante = ?, limite_copias = ? WHERE id = ?";

        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            preencherParametros(comando, carta);
            comando.setLong(8, carta.getId());
            if (comando.executeUpdate() == 0) throw new SQLException("A carta não foi encontrada para atualização.");
        }
    }

    @Override
    public void excluir(long id) throws SQLException {
        String sql = "DELETE FROM dbo.carta WHERE id = ?";
        try (Connection conexao = Conexao.obterConexao();
             PreparedStatement comando = conexao.prepareStatement(sql)) {
            comando.setLong(1, id);
            if (comando.executeUpdate() == 0) throw new SQLException("A carta não foi encontrada para exclusão.");
        }
    }

    private void preencherParametros(PreparedStatement comando, CartaDTO carta) throws SQLException {
        comando.setString(1, carta.getNomeIngles());
        comando.setString(2, carta.getNomeLocalizado());
        comando.setString(3, carta.getTipoCarta());
        comando.setString(4, carta.getIdentidadeCor());
        comando.setBoolean(5, carta.isTerrenoBasico());
        comando.setBoolean(6, carta.isPodeSerComandante());
        comando.setInt(7, carta.getLimiteCopias());
    }

    private CartaDTO mapear(ResultSet resultado) throws SQLException {
        CartaDTO carta = new CartaDTO();
        carta.setId(resultado.getLong("id"));
        carta.setNomeIngles(resultado.getString("nome_ingles"));
        carta.setNomeLocalizado(resultado.getString("nome_localizado"));
        carta.setTipoCarta(resultado.getString("tipo_carta"));
        carta.setIdentidadeCor(resultado.getString("identidade_cor"));
        carta.setTerrenoBasico(resultado.getBoolean("terreno_basico"));
        carta.setPodeSerComandante(resultado.getBoolean("pode_ser_comandante"));
        carta.setLimiteCopias(resultado.getInt("limite_copias"));
        return carta;
    }
}

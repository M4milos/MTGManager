package br.com.mtgmanager.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import br.com.mtgmanager.config.Conexao;
import br.com.mtgmanager.dao.JogadorDAO;
import br.com.mtgmanager.dto.JogadorDTO;

public class JogadorDAOImpl implements JogadorDAO {
    @Override public List<JogadorDTO> listar(String filtro) throws SQLException {
        String sql = "SELECT id,nome,email,data_cadastro FROM dbo.jogador "
                + "WHERE (? IS NULL OR nome LIKE ? OR email LIKE ?) ORDER BY nome";
        List<JogadorDTO> lista = new ArrayList<>();
        try (Connection c = Conexao.obterConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            String f = filtro == null || filtro.isBlank() ? null : "%" + filtro.trim() + "%";
            ps.setString(1, f); ps.setString(2, f); ps.setString(3, f);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    JogadorDTO d = new JogadorDTO();
                    d.setId(rs.getLong("id")); d.setNome(rs.getString("nome")); d.setEmail(rs.getString("email"));
                    Timestamp ts = rs.getTimestamp("data_cadastro");
                    if (ts != null) d.setDataCadastro(ts.toLocalDateTime());
                    lista.add(d);
                }
            }
        }
        return lista;
    }
    @Override public void inserir(JogadorDTO d) throws SQLException {
        String sql = "INSERT INTO dbo.jogador(nome,email) VALUES(?,?)";
        try (Connection c = Conexao.obterConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.getNome().trim()); ps.setString(2, d.getEmail().trim()); ps.executeUpdate();
        }
    }
    @Override public void atualizar(JogadorDTO d) throws SQLException {
        String sql = "UPDATE dbo.jogador SET nome=?,email=? WHERE id=?";
        try (Connection c = Conexao.obterConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, d.getNome().trim()); ps.setString(2, d.getEmail().trim()); ps.setLong(3, d.getId());
            if (ps.executeUpdate() == 0) throw new SQLException("Jogador não encontrado.");
        }
    }
    @Override public void excluir(long id) throws SQLException {
        String sql = "DELETE FROM dbo.jogador WHERE id=?";
        try (Connection c = Conexao.obterConexao(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            if (ps.executeUpdate() == 0) throw new SQLException("Jogador não encontrado.");
        }
    }
}

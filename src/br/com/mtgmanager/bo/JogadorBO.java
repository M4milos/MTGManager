package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dao.JogadorDAO;
import br.com.mtgmanager.dto.JogadorDTO;

public class JogadorBO {
    private final JogadorDAO dao;
    public JogadorBO(JogadorDAO dao) { this.dao = dao; }
    public List<JogadorDTO> listar(String filtro) throws SQLException { return dao.listar(filtro); }
    public void salvar(JogadorDTO d) throws SQLException {
        if (d == null || d.getNome() == null || d.getNome().isBlank()) throw new IllegalArgumentException("Informe o nome do jogador.");
        if (d.getEmail() == null || !d.getEmail().matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"))
            throw new IllegalArgumentException("Informe um e-mail válido.");
        d.setNome(d.getNome().trim()); d.setEmail(d.getEmail().trim().toLowerCase());
        if (d.getId() > 0) dao.atualizar(d); else dao.inserir(d);
    }
    public void excluir(long id) throws SQLException { if (id <= 0) throw new IllegalArgumentException("Jogador inválido."); dao.excluir(id); }
}

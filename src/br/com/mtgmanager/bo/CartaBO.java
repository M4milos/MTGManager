package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import br.com.mtgmanager.dao.CartaDAO;
import br.com.mtgmanager.dto.CartaDTO;

/** Regras de negócio e validações relacionadas ao cadastro de cartas. */
public class CartaBO {
    private static final Set<Character> CORES_VALIDAS = Set.of('W', 'U', 'B', 'R', 'G');
    private final CartaDAO cartaDAO;

    public CartaBO(CartaDAO cartaDAO) {
        this.cartaDAO = cartaDAO;
    }

    public void cadastrar(CartaDTO carta) throws SQLException {
        validar(carta);

        if (cartaDAO.buscarPorNome(carta.getNomeIngles().trim()).isPresent()) {
            throw new IllegalArgumentException("Já existe uma carta cadastrada com esse nome.");
        }

        carta.setNomeIngles(carta.getNomeIngles().trim());
        carta.setIdentidadeCor(normalizarIdentidade(carta.getIdentidadeCor()));
        cartaDAO.inserir(carta);
    }

    public Optional<CartaDTO> buscarPorNome(String nome) throws SQLException {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("Informe o nome da carta.");
        }
        return cartaDAO.buscarPorNome(nome.trim());
    }

    public List<CartaDTO> listarTodos() throws SQLException {
        return cartaDAO.listarTodos();
    }

    public List<CartaDTO> pesquisarPaginado(String termo, int pagina, int tamanhoPagina) throws SQLException {
        if (pagina < 0) throw new IllegalArgumentException("Página inválida.");
        if (tamanhoPagina < 1 || tamanhoPagina > 200) throw new IllegalArgumentException("Tamanho de página inválido.");
        return cartaDAO.pesquisarPaginado(termo, pagina, tamanhoPagina);
    }

    public int contar(String termo) throws SQLException {
        return cartaDAO.contar(termo);
    }

    public List<CartaDTO> listarRecentes(int limite) throws SQLException {
        return cartaDAO.listarRecentes(limite);
    }

    public void atualizar(CartaDTO carta) throws SQLException {
        validar(carta);
        Optional<CartaDTO> existente = cartaDAO.buscarPorNome(carta.getNomeIngles().trim());
        if (existente.isPresent() && existente.get().getId() != carta.getId()) {
            throw new IllegalArgumentException("Já existe outra carta cadastrada com esse nome.");
        }
        carta.setNomeIngles(carta.getNomeIngles().trim());
        carta.setIdentidadeCor(normalizarIdentidade(carta.getIdentidadeCor()));
        cartaDAO.atualizar(carta);
    }

    public void excluir(long id) throws SQLException {
        if (id <= 0) throw new IllegalArgumentException("Identificador da carta inválido.");
        cartaDAO.excluir(id);
    }

    private void validar(CartaDTO carta) {
        if (carta == null) {
            throw new IllegalArgumentException("A carta não foi informada.");
        }
        if (carta.getNomeIngles() == null || carta.getNomeIngles().isBlank()) {
            throw new IllegalArgumentException("O nome em inglês é obrigatório.");
        }
        if (carta.getTipoCarta() == null || carta.getTipoCarta().isBlank()) {
            throw new IllegalArgumentException("O tipo da carta é obrigatório.");
        }
        if (carta.getLimiteCopias() < 1) {
            throw new IllegalArgumentException("O limite de cópias deve ser maior que zero.");
        }
        normalizarIdentidade(carta.getIdentidadeCor());
    }

    private String normalizarIdentidade(String identidade) {
        String valor = identidade == null ? "" : identidade.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
        for (char cor : valor.toCharArray()) {
            if (!CORES_VALIDAS.contains(cor)) {
                throw new IllegalArgumentException("Identidade de cor inválida. Use apenas W, U, B, R e G.");
            }
        }
        return valor.chars().distinct()
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }
}

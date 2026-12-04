package br.com.mtgmanager.dto;

public class ErroValidacaoDTO {
    private Long cartaId;
    private String cartaNome;
    private String regra;
    private String descricao;
    public Long getCartaId() { return cartaId; }
    public void setCartaId(Long cartaId) { this.cartaId = cartaId; }
    public String getCartaNome() { return cartaNome; }
    public void setCartaNome(String cartaNome) { this.cartaNome = cartaNome; }
    public String getRegra() { return regra; }
    public void setRegra(String regra) { this.regra = regra; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
}

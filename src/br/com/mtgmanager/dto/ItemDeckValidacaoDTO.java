package br.com.mtgmanager.dto;

public class ItemDeckValidacaoDTO {
    private long cartaId;
    private String nome;
    private String identidadeCor;
    private boolean terrenoBasico;
    private int limiteCopias;
    private int quantidade;
    private String legalidade;
    private boolean banida;

    public long getCartaId() { return cartaId; }
    public void setCartaId(long cartaId) { this.cartaId = cartaId; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getIdentidadeCor() { return identidadeCor; }
    public void setIdentidadeCor(String identidadeCor) { this.identidadeCor = identidadeCor; }
    public boolean isTerrenoBasico() { return terrenoBasico; }
    public void setTerrenoBasico(boolean terrenoBasico) { this.terrenoBasico = terrenoBasico; }
    public int getLimiteCopias() { return limiteCopias; }
    public void setLimiteCopias(int limiteCopias) { this.limiteCopias = limiteCopias; }
    public int getQuantidade() { return quantidade; }
    public void setQuantidade(int quantidade) { this.quantidade = quantidade; }
    public String getLegalidade() { return legalidade; }
    public void setLegalidade(String legalidade) { this.legalidade = legalidade; }
    public boolean isBanida() { return banida; }
    public void setBanida(boolean banida) { this.banida = banida; }
}

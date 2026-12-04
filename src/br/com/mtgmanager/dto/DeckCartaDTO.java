package br.com.mtgmanager.dto;

public class DeckCartaDTO {
    private long cartaId;
    private String nomeCarta;
    private String tipoCarta;
    private String identidadeCor;
    private int quantidade;
    private boolean terrenoBasico;

    public long getCartaId() { return cartaId; }
    public void setCartaId(long cartaId) { this.cartaId = cartaId; }
    public String getNomeCarta() { return nomeCarta; }
    public void setNomeCarta(String nomeCarta) { this.nomeCarta = nomeCarta; }
    public String getTipoCarta() { return tipoCarta; }
    public void setTipoCarta(String tipoCarta) { this.tipoCarta = tipoCarta; }
    public String getIdentidadeCor() { return identidadeCor; }
    public void setIdentidadeCor(String identidadeCor) { this.identidadeCor = identidadeCor; }
    public int getQuantidade() { return quantidade; }
    public void setQuantidade(int quantidade) { this.quantidade = quantidade; }
    public boolean isTerrenoBasico() { return terrenoBasico; }
    public void setTerrenoBasico(boolean terrenoBasico) { this.terrenoBasico = terrenoBasico; }
}

package br.com.mtgmanager.dto;

public class CartaDTO {
    private long id;
    private String nomeIngles;
    private String nomeLocalizado;
    private String tipoCarta;
    private String identidadeCor;
    private boolean terrenoBasico;
    private boolean podeSerComandante;
    private int limiteCopias;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getNomeIngles() { return nomeIngles; }
    public void setNomeIngles(String nomeIngles) { this.nomeIngles = nomeIngles; }

    public String getNomeLocalizado() { return nomeLocalizado; }
    public void setNomeLocalizado(String nomeLocalizado) { this.nomeLocalizado = nomeLocalizado; }

    public String getTipoCarta() { return tipoCarta; }
    public void setTipoCarta(String tipoCarta) { this.tipoCarta = tipoCarta; }

    public String getIdentidadeCor() { return identidadeCor; }
    public void setIdentidadeCor(String identidadeCor) { this.identidadeCor = identidadeCor; }

    public boolean isTerrenoBasico() { return terrenoBasico; }
    public void setTerrenoBasico(boolean terrenoBasico) { this.terrenoBasico = terrenoBasico; }

    public boolean isPodeSerComandante() { return podeSerComandante; }
    public void setPodeSerComandante(boolean podeSerComandante) { this.podeSerComandante = podeSerComandante; }

    public int getLimiteCopias() { return limiteCopias; }
    public void setLimiteCopias(int limiteCopias) { this.limiteCopias = limiteCopias; }
}

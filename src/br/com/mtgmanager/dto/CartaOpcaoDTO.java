package br.com.mtgmanager.dto;

public class CartaOpcaoDTO {
    private long id;
    private String nome;
    private String nomeLocalizado;
    private String tipo;
    private String identidadeCor;
    private String custoMana;
    private boolean terrenoBasico;
    private boolean podeSerComandante;
    private int limiteCopias;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getNomeLocalizado() { return nomeLocalizado; }
    public void setNomeLocalizado(String nomeLocalizado) { this.nomeLocalizado = nomeLocalizado; }
    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }
    public String getIdentidadeCor() { return identidadeCor; }
    public void setIdentidadeCor(String identidadeCor) { this.identidadeCor = identidadeCor; }
    public String getCustoMana() { return custoMana; }
    public void setCustoMana(String custoMana) { this.custoMana = custoMana; }
    public boolean isTerrenoBasico() { return terrenoBasico; }
    public void setTerrenoBasico(boolean terrenoBasico) { this.terrenoBasico = terrenoBasico; }
    public boolean isPodeSerComandante() { return podeSerComandante; }
    public void setPodeSerComandante(boolean podeSerComandante) { this.podeSerComandante = podeSerComandante; }
    public int getLimiteCopias() { return limiteCopias; }
    public void setLimiteCopias(int limiteCopias) { this.limiteCopias = limiteCopias; }
    @Override public String toString() { return nome + (custoMana == null || custoMana.isBlank() ? "" : "  " + custoMana); }
}

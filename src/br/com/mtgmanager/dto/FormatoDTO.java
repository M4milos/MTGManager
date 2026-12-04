package br.com.mtgmanager.dto;

public class FormatoDTO {
    private long id;
    private String nome;
    private int tamanhoMinimo;
    private int tamanhoMaximo;
    private int limiteCopias;
    private boolean exigeComandante;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public int getTamanhoMinimo() { return tamanhoMinimo; }
    public void setTamanhoMinimo(int tamanhoMinimo) { this.tamanhoMinimo = tamanhoMinimo; }
    public int getTamanhoMaximo() { return tamanhoMaximo; }
    public void setTamanhoMaximo(int tamanhoMaximo) { this.tamanhoMaximo = tamanhoMaximo; }
    public int getLimiteCopias() { return limiteCopias; }
    public void setLimiteCopias(int limiteCopias) { this.limiteCopias = limiteCopias; }
    public boolean isExigeComandante() { return exigeComandante; }
    public void setExigeComandante(boolean exigeComandante) { this.exigeComandante = exigeComandante; }
    @Override public String toString() { return nome; }
}

package br.com.mtgmanager.dto;

public class DeckValidacaoDTO {
    private long id;
    private long formatoId;
    private String nome;
    private String formatoNome;
    private int tamanhoMinimo;
    private int tamanhoMaximo;
    private int limiteCopias;
    private boolean exigeComandante;
    private Long comandanteId;
    private String comandanteNome;
    private String comandanteIdentidade;
    private boolean comandantePodeSer;

    public long getId() { return id; }
    public long getFormatoId() { return formatoId; }
    public void setFormatoId(long formatoId) { this.formatoId = formatoId; }
    public void setId(long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getFormatoNome() { return formatoNome; }
    public void setFormatoNome(String formatoNome) { this.formatoNome = formatoNome; }
    public int getTamanhoMinimo() { return tamanhoMinimo; }
    public void setTamanhoMinimo(int tamanhoMinimo) { this.tamanhoMinimo = tamanhoMinimo; }
    public int getTamanhoMaximo() { return tamanhoMaximo; }
    public void setTamanhoMaximo(int tamanhoMaximo) { this.tamanhoMaximo = tamanhoMaximo; }
    public int getLimiteCopias() { return limiteCopias; }
    public void setLimiteCopias(int limiteCopias) { this.limiteCopias = limiteCopias; }
    public boolean isExigeComandante() { return exigeComandante; }
    public void setExigeComandante(boolean exigeComandante) { this.exigeComandante = exigeComandante; }
    public Long getComandanteId() { return comandanteId; }
    public void setComandanteId(Long comandanteId) { this.comandanteId = comandanteId; }
    public String getComandanteNome() { return comandanteNome; }
    public void setComandanteNome(String comandanteNome) { this.comandanteNome = comandanteNome; }
    public String getComandanteIdentidade() { return comandanteIdentidade; }
    public void setComandanteIdentidade(String comandanteIdentidade) { this.comandanteIdentidade = comandanteIdentidade; }
    public boolean isComandantePodeSer() { return comandantePodeSer; }
    public void setComandantePodeSer(boolean comandantePodeSer) { this.comandantePodeSer = comandantePodeSer; }
}

package br.com.mtgmanager.dto;

import java.time.LocalDateTime;

public class DeckDTO {
    private long id;
    private long jogadorId;
    private String jogadorNome;
    private long formatoId;
    private String formatoNome;
    private Long comandanteId;
    private String comandanteNome;
    private String nome;
    private LocalDateTime dataCriacao;
    private boolean ativo = true;
    private int totalCartas;
    private Boolean ultimaValidacaoAprovada;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getJogadorId() { return jogadorId; }
    public void setJogadorId(long jogadorId) { this.jogadorId = jogadorId; }
    public String getJogadorNome() { return jogadorNome; }
    public void setJogadorNome(String jogadorNome) { this.jogadorNome = jogadorNome; }
    public long getFormatoId() { return formatoId; }
    public void setFormatoId(long formatoId) { this.formatoId = formatoId; }
    public String getFormatoNome() { return formatoNome; }
    public void setFormatoNome(String formatoNome) { this.formatoNome = formatoNome; }
    public Long getComandanteId() { return comandanteId; }
    public void setComandanteId(Long comandanteId) { this.comandanteId = comandanteId; }
    public String getComandanteNome() { return comandanteNome; }
    public void setComandanteNome(String comandanteNome) { this.comandanteNome = comandanteNome; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public LocalDateTime getDataCriacao() { return dataCriacao; }
    public void setDataCriacao(LocalDateTime dataCriacao) { this.dataCriacao = dataCriacao; }
    public boolean isAtivo() { return ativo; }
    public void setAtivo(boolean ativo) { this.ativo = ativo; }
    public int getTotalCartas() { return totalCartas; }
    public void setTotalCartas(int totalCartas) { this.totalCartas = totalCartas; }
    public Boolean getUltimaValidacaoAprovada() { return ultimaValidacaoAprovada; }
    public void setUltimaValidacaoAprovada(Boolean ultimaValidacaoAprovada) { this.ultimaValidacaoAprovada = ultimaValidacaoAprovada; }
    @Override public String toString() { return nome; }
}

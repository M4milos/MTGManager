package br.com.mtgmanager.dto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ValidacaoResultadoDTO {
    private long id;
    private long deckId;
    private String deckNome;
    private boolean aprovado;
    private int totalCartas;
    private String resumo;
    private LocalDateTime dataValidacao;
    private final List<ErroValidacaoDTO> erros = new ArrayList<>();
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getDeckId() { return deckId; }
    public void setDeckId(long deckId) { this.deckId = deckId; }
    public String getDeckNome() { return deckNome; }
    public void setDeckNome(String deckNome) { this.deckNome = deckNome; }
    public boolean isAprovado() { return aprovado; }
    public void setAprovado(boolean aprovado) { this.aprovado = aprovado; }
    public int getTotalCartas() { return totalCartas; }
    public void setTotalCartas(int totalCartas) { this.totalCartas = totalCartas; }
    public String getResumo() { return resumo; }
    public void setResumo(String resumo) { this.resumo = resumo; }
    public LocalDateTime getDataValidacao() { return dataValidacao; }
    public void setDataValidacao(LocalDateTime dataValidacao) { this.dataValidacao = dataValidacao; }
    public List<ErroValidacaoDTO> getErros() { return erros; }
}

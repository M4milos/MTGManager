package br.com.mtgmanager.dto;

public class InscricaoDTO {
    private long jogadorId;
    private String jogadorNome;
    private long deckId;
    private String deckNome;
    private String status;
    public long getJogadorId() { return jogadorId; }
    public void setJogadorId(long jogadorId) { this.jogadorId = jogadorId; }
    public String getJogadorNome() { return jogadorNome; }
    public void setJogadorNome(String jogadorNome) { this.jogadorNome = jogadorNome; }
    public long getDeckId() { return deckId; }
    public void setDeckId(long deckId) { this.deckId = deckId; }
    public String getDeckNome() { return deckNome; }
    public void setDeckNome(String deckNome) { this.deckNome = deckNome; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}

package br.com.mtgmanager.dto;

public class RelatorioJogadorDTO {
    private String jogador;
    private int partidas;
    private int vitorias;
    private double pontos;
    public String getJogador() { return jogador; }
    public void setJogador(String jogador) { this.jogador = jogador; }
    public int getPartidas() { return partidas; }
    public void setPartidas(int partidas) { this.partidas = partidas; }
    public int getVitorias() { return vitorias; }
    public void setVitorias(int vitorias) { this.vitorias = vitorias; }
    public double getPontos() { return pontos; }
    public void setPontos(double pontos) { this.pontos = pontos; }
}

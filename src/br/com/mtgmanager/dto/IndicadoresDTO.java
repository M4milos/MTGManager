package br.com.mtgmanager.dto;

public class IndicadoresDTO {
    private long jogadores;
    private long decks;
    private long cartas;
    private long torneiosAtivos;
    private long decksAprovados;
    public long getJogadores(){return jogadores;} public void setJogadores(long v){jogadores=v;}
    public long getDecks(){return decks;} public void setDecks(long v){decks=v;}
    public long getCartas(){return cartas;} public void setCartas(long v){cartas=v;}
    public long getTorneiosAtivos(){return torneiosAtivos;} public void setTorneiosAtivos(long v){torneiosAtivos=v;}
    public long getDecksAprovados(){return decksAprovados;} public void setDecksAprovados(long v){decksAprovados=v;}
}

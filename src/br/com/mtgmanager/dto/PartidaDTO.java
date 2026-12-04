package br.com.mtgmanager.dto;

import java.util.ArrayList;
import java.util.List;

public class PartidaDTO {
    private long id;
    private int rodada;
    private int mesa;
    private final List<PartidaParticipanteDTO> participantes=new ArrayList<>();
    public long getId(){return id;} public void setId(long v){id=v;}
    public int getRodada(){return rodada;} public void setRodada(int v){rodada=v;}
    public int getMesa(){return mesa;} public void setMesa(int v){mesa=v;}
    public List<PartidaParticipanteDTO> getParticipantes(){return participantes;}
    public String getVencedor(){return participantes.stream().filter(PartidaParticipanteDTO::isVenceu).map(PartidaParticipanteDTO::getJogadorNome).findFirst().orElse("Pendente");}
    public String getNomesParticipantes(){return participantes.stream().map(PartidaParticipanteDTO::getJogadorNome).reduce((a,b)->a+", "+b).orElse("");}
}

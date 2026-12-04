package br.com.mtgmanager.dto;

public class PartidaParticipanteDTO {
    private long inscricaoId;
    private String jogadorNome;
    private double pontos;
    private Integer colocacao;
    private boolean venceu;
    public long getInscricaoId(){return inscricaoId;} public void setInscricaoId(long v){inscricaoId=v;}
    public String getJogadorNome(){return jogadorNome;} public void setJogadorNome(String v){jogadorNome=v;}
    public double getPontos(){return pontos;} public void setPontos(double v){pontos=v;}
    public Integer getColocacao(){return colocacao;} public void setColocacao(Integer v){colocacao=v;}
    public boolean isVenceu(){return venceu;} public void setVenceu(boolean v){venceu=v;}
    @Override public String toString(){return jogadorNome;}
}

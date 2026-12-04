package br.com.mtgmanager.dto;

public class RelatorioItemDTO {
    private String titulo;
    private String detalhe;
    private long quantidade;
    private double valor;
    public String getTitulo(){return titulo;}
    public void setTitulo(String titulo){this.titulo=titulo;}
    public String getDetalhe(){return detalhe;}
    public void setDetalhe(String detalhe){this.detalhe=detalhe;}
    public long getQuantidade(){return quantidade;}
    public void setQuantidade(long quantidade){this.quantidade=quantidade;}
    public double getValor(){return valor;}
    public void setValor(double valor){this.valor=valor;}
}

package br.com.mtgmanager.dto;

import java.time.LocalDate;

public class TorneioDTO {
    private long id;
    private long formatoId;
    private String formatoNome;
    private String nome;
    private LocalDate dataInicio;
    private LocalDate dataFim;
    private String status;
    private int inscritos;
    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getFormatoId() { return formatoId; }
    public void setFormatoId(long formatoId) { this.formatoId = formatoId; }
    public String getFormatoNome() { return formatoNome; }
    public void setFormatoNome(String formatoNome) { this.formatoNome = formatoNome; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public LocalDate getDataInicio() { return dataInicio; }
    public void setDataInicio(LocalDate dataInicio) { this.dataInicio = dataInicio; }
    public LocalDate getDataFim() { return dataFim; }
    public void setDataFim(LocalDate dataFim) { this.dataFim = dataFim; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getInscritos() { return inscritos; }
    public void setInscritos(int inscritos) { this.inscritos = inscritos; }
}

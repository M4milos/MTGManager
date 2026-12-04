package br.com.mtgmanager.dto;

import java.time.LocalDateTime;

public class JogadorDTO {
    private long id;
    private String nome;
    private String email;
    private LocalDateTime dataCadastro;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public LocalDateTime getDataCadastro() { return dataCadastro; }
    public void setDataCadastro(LocalDateTime dataCadastro) { this.dataCadastro = dataCadastro; }
    @Override public String toString() { return nome + " (" + email + ")"; }
}

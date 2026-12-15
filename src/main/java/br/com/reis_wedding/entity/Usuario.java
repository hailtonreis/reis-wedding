package br.com.reis_wedding.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(nullable = false)
    private String senha;

    @Column(nullable = false, length = 30)
    private String role;

    // =========================================================
    // STATUS DO USUARIO
    // =========================================================

    @Column(nullable = false, columnDefinition = "boolean default true")
    private Boolean ativo = true;

    // =========================================================
    // CONTROLE DE VERSAO DO TOKEN JWT
    // =========================================================

    @Column(
        name = "token_version",
        nullable = false,
        columnDefinition = "bigint default 0"
    )
    private Long tokenVersion = 0L;

    // =========================================================
    // RELACIONAMENTO COM CASAMENTO
    // =========================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "casamento_id")
    private Casamento casamento;

    // =========================================================
    // CONSTRUTOR
    // =========================================================

    public Usuario() {
    }

    // =========================================================
    // GETTERS E SETTERS
    // =========================================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public Long getTokenVersion() {
        return tokenVersion;
    }

    public void setTokenVersion(Long tokenVersion) {
        this.tokenVersion = tokenVersion;
    }

    public Casamento getCasamento() {
        return casamento;
    }

    public void setCasamento(Casamento casamento) {
        this.casamento = casamento;
    }

    // =========================================================
    // INVALIDACAO DOS TOKENS JWT
    // =========================================================

    public void incrementarTokenVersion() {
        this.tokenVersion++;
    }
}

// =============================================================
// FIM DO ARQUIVO USUARIO.JAVA
// REIS WEDDING
// =============================================================
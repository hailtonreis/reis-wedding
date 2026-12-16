package br.com.reis_wedding.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnore;

import br.com.reis_wedding.enums.PixTipoChave;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "casamentos")
public class Casamento {

    // =========================================================
    // IDENTIFICACAO E DADOS DO CASAMENTO
    // =========================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome_noivo", nullable = false, length = 100)
    private String nomeNoivo;

    @Column(name = "nome_noiva", nullable = false, length = 100)
    private String nomeNoiva;

    @Column(name = "data_evento", nullable = false)
    private LocalDate dataEvento;

    @Column(name = "data_limite_rsvp")
    private LocalDate dataLimiteRsvp;

    @Column(nullable = false)
    private Boolean ativo = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "slug", length = 100, unique = true)
    private String slug;

    // =========================================================
    // CONFIGURACOES DE RECEBIMENTO VIA PIX
    // =========================================================

    @JsonIgnore
    @Column(
        name = "pix_habilitado",
        nullable = false,
        columnDefinition = "boolean default false"
    )
    private Boolean pixHabilitado = false;

    @JsonIgnore
    @Enumerated(EnumType.STRING)
    @Column(name = "pix_tipo_chave", length = 20)
    private PixTipoChave pixTipoChave;

    @JsonIgnore
    @Column(name = "pix_chave", length = 77)
    private String pixChave;

    @JsonIgnore
    @Column(name = "pix_nome_beneficiario", length = 25)
    private String pixNomeBeneficiario;

    @JsonIgnore
    @Column(name = "pix_cidade_beneficiario", length = 15)
    private String pixCidadeBeneficiario;

    // =========================================================
    // GETTERS E SETTERS - DADOS DO CASAMENTO
    // =========================================================

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNomeNoivo() {
        return nomeNoivo;
    }

    public void setNomeNoivo(String nomeNoivo) {
        this.nomeNoivo = nomeNoivo;
    }

    public String getNomeNoiva() {
        return nomeNoiva;
    }

    public void setNomeNoiva(String nomeNoiva) {
        this.nomeNoiva = nomeNoiva;
    }

    public LocalDate getDataEvento() {
        return dataEvento;
    }

    public void setDataEvento(LocalDate dataEvento) {
        this.dataEvento = dataEvento;
    }

    public LocalDate getDataLimiteRsvp() {
        return dataLimiteRsvp;
    }

    public void setDataLimiteRsvp(LocalDate dataLimiteRsvp) {
        this.dataLimiteRsvp = dataLimiteRsvp;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void setAtivo(Boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    // =========================================================
    // GETTERS E SETTERS - CONFIGURACOES PIX
    // =========================================================

    public Boolean getPixHabilitado() {
        return pixHabilitado;
    }

    public void setPixHabilitado(Boolean pixHabilitado) {
        this.pixHabilitado = pixHabilitado;
    }

    public PixTipoChave getPixTipoChave() {
        return pixTipoChave;
    }

    public void setPixTipoChave(PixTipoChave pixTipoChave) {
        this.pixTipoChave = pixTipoChave;
    }

    public String getPixChave() {
        return pixChave;
    }

    public void setPixChave(String pixChave) {
        this.pixChave = pixChave;
    }

    public String getPixNomeBeneficiario() {
        return pixNomeBeneficiario;
    }

    public void setPixNomeBeneficiario(String pixNomeBeneficiario) {
        this.pixNomeBeneficiario = pixNomeBeneficiario;
    }

    public String getPixCidadeBeneficiario() {
        return pixCidadeBeneficiario;
    }

    public void setPixCidadeBeneficiario(String pixCidadeBeneficiario) {
        this.pixCidadeBeneficiario = pixCidadeBeneficiario;
    }

}

// FIM DO ARQUIVO
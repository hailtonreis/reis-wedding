package br.com.reis_wedding.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

// =========================================================
// DTO - ATUALIZAÇÃO DE CONVITE
// Reis Wedding
// =========================================================

public class AtualizacaoConviteRequestDTO {

    @NotBlank(message = "O nome do convidado é obrigatório.")
    @Size(
        max = 150,
        message = "O nome não pode ultrapassar 150 caracteres."
    )
    private String nomeConvidado;

    @Size(
        max = 20,
        message = "O telefone não pode ultrapassar 20 caracteres."
    )
    private String telefone;

    @NotNull(message = "O limite de acompanhantes é obrigatório.")
    @PositiveOrZero(
        message = "O limite de acompanhantes não pode ser negativo."
    )
    private Integer limiteAcompanhantes;

    // =========================================================
    // GETTERS E SETTERS
    // =========================================================

    public String getNomeConvidado() {
        return nomeConvidado;
    }

    public void setNomeConvidado(String nomeConvidado) {
        this.nomeConvidado = nomeConvidado;
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public Integer getLimiteAcompanhantes() {
        return limiteAcompanhantes;
    }

    public void setLimiteAcompanhantes(Integer limiteAcompanhantes) {
        this.limiteAcompanhantes = limiteAcompanhantes;
    }

    // =========================================================
    // FIM DO ARQUIVO
    // =========================================================
}

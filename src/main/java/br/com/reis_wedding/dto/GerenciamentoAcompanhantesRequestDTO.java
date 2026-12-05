
package br.com.reis_wedding.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class GerenciamentoAcompanhantesRequestDTO {

    @NotNull(message = "A lista de acompanhantes deve ser informada.")
    private List<@NotNull @Valid AcompanhanteDTO> acompanhantes;

    public List<AcompanhanteDTO> getAcompanhantes() {
        return acompanhantes;
    }

    public void setAcompanhantes(
            List<AcompanhanteDTO> acompanhantes) {
        this.acompanhantes = acompanhantes;
    }

    public static class AcompanhanteDTO {

        @Positive(message = "O ID do acompanhante deve ser positivo.")
        private Long id;

        @NotBlank(message = "O nome do acompanhante é obrigatório.")
        @Size(max = 150, message = "O nome deve ter até 150 caracteres.")
        private String nome;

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
    }
}

// FIM DO ARQUIVO

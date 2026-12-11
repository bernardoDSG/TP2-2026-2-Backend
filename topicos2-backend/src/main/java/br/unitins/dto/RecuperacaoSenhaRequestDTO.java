package br.unitins.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecuperacaoSenhaRequestDTO(
        @NotBlank @Email @Size(max = 160) String email) {
}

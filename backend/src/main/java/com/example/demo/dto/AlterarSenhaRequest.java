package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlterarSenhaRequest(
		@NotBlank @Size(max = 72) String senhaAtual,
		@NotBlank @Size(min = 10, max = 72, message = "A nova senha deve ter entre 10 e 72 caracteres") String novaSenha) {
}

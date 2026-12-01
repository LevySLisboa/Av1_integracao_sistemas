package com.example.demo.dto;

/** Resposta do login/refresh. expiresIn = validade do access token, em segundos. */
public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
		UsuarioResponse usuario) {
}

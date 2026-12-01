package com.example.demo.controllers;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.demo.dto.AlterarSenhaRequest;
import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.RefreshRequest;
import com.example.demo.dto.TokenResponse;
import com.example.demo.security.UsuarioPrincipal;
import com.example.demo.services.AutenticacaoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
public class AuthController {

	private final AutenticacaoService autenticacao;

	public AuthController(AutenticacaoService autenticacao) {
		this.autenticacao = autenticacao;
	}

	/** Email + senha -> access token (JWT) e refresh token. */
	@PostMapping("/login")
	public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
		return ResponseEntity.ok(autenticacao.login(req));
	}

	/** Troca um refresh token válido por um novo par de tokens (o antigo é revogado). */
	@PostMapping("/refresh")
	public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest req) {
		return ResponseEntity.ok(autenticacao.refresh(req.refreshToken()));
	}

	/** Revoga o refresh token. Público de propósito: o access token pode já ter expirado. */
	@PostMapping("/logout")
	public ResponseEntity<Map<String, String>> logout(@Valid @RequestBody RefreshRequest req) {
		autenticacao.logout(req.refreshToken());
		return ResponseEntity.ok(Map.of("mensagem", "Logout realizado com sucesso."));
	}

	/** Troca a senha do usuário logado. Encerra todas as sessões: é preciso entrar de novo. */
	@PostMapping("/alterar-senha")
	public ResponseEntity<Map<String, String>> alterarSenha(@Valid @RequestBody AlterarSenhaRequest req,
			@AuthenticationPrincipal UsuarioPrincipal usuario) {
		autenticacao.alterarSenha(usuario.id(), req.senhaAtual(), req.novaSenha());
		return ResponseEntity.ok(Map.of("mensagem", "Senha alterada. Entre novamente."));
	}

	@GetMapping("/me")
	public Map<String, Object> me(@AuthenticationPrincipal UsuarioPrincipal usuario) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("id", usuario.id());
		corpo.put("nome", usuario.nome());
		corpo.put("email", usuario.email());
		corpo.put("papel", usuario.papel());
		corpo.put("matricula", usuario.matricula());
		return corpo;
	}
}

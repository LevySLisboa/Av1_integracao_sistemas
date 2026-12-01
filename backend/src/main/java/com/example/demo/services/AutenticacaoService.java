package com.example.demo.services;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.demo.dto.LoginRequest;
import com.example.demo.dto.TokenResponse;
import com.example.demo.dto.UsuarioResponse;
import com.example.demo.exception.MuitasTentativasException;
import com.example.demo.exception.NaoAutenticadoException;
import com.example.demo.exception.RequisicaoInvalidaException;
import com.example.demo.models.entity.Usuario;
import com.example.demo.models.repository.Usuarios;

/** Login (email + senha) -> access token JWT + refresh token. Também renova e encerra a sessão. */
@Service
public class AutenticacaoService {

	private static final String MSG_CREDENCIAIS = "Credenciais inválidas.";

	private final Usuarios usuarios;
	private final PasswordEncoder encoder;
	private final JwtService jwt;
	private final RefreshTokenService refreshTokens;
	private final EventoService eventos;
	private final String hashFicticio;
	private final int maxFalhas;
	private final long bloqueioMinutos;

	public AutenticacaoService(Usuarios usuarios, PasswordEncoder encoder, JwtService jwt,
			RefreshTokenService refreshTokens, EventoService eventos,
			@Value("${app.auth.max-falhas-login:5}") int maxFalhas,
			@Value("${app.auth.bloqueio-minutos:15}") long bloqueioMinutos) {
		this.usuarios = usuarios;
		this.encoder = encoder;
		this.jwt = jwt;
		this.refreshTokens = refreshTokens;
		this.eventos = eventos;
		this.maxFalhas = maxFalhas;
		this.bloqueioMinutos = bloqueioMinutos;
		// gasta o mesmo tempo de BCrypt quando o email não existe (evita enumeração por tempo de resposta)
		this.hashFicticio = encoder.encode("senha-ficticia-para-equalizar-tempo");
	}

	public TokenResponse login(LoginRequest req) {
		Usuario u = usuarios.findByEmail(req.email().trim().toLowerCase()).orElse(null);

		if (u == null) {
			encoder.matches(req.senha(), hashFicticio);
			eventos.loginFalha(req.email(), "email desconhecido");
			throw new NaoAutenticadoException(MSG_CREDENCIAIS);
		}
		if (u.getBloqueadoAte() != null && u.getBloqueadoAte().isAfter(Instant.now())) {
			eventos.loginFalha(u.getEmail(), "conta bloqueada");
			throw new MuitasTentativasException(
					"Conta temporariamente bloqueada por excesso de tentativas. Tente novamente mais tarde.");
		}
		if (!encoder.matches(req.senha(), u.getSenhaHash())) {
			boolean bloqueou = registrarFalha(u);
			eventos.loginFalha(u.getEmail(), "senha incorreta");
			if (bloqueou) {
				eventos.contaBloqueada(u.getEmail());
			}
			throw new NaoAutenticadoException(MSG_CREDENCIAIS);
		}

		u.setTentativasFalhas(0);
		u.setBloqueadoAte(null);
		u.setUltimoLogin(Instant.now());
		usuarios.save(u);

		eventos.loginSucesso(u.getEmail(), u.getPapel().name());
		return montar(u, refreshTokens.emitir(u.getId()));
	}

	public TokenResponse refresh(String refreshToken) {
		RefreshTokenService.Rotacao rotacao = refreshTokens.rotacionar(refreshToken);
		Usuario u = usuarios.findById(rotacao.usuarioId())
				.orElseThrow(() -> new NaoAutenticadoException("Sessão inválida. Faça login novamente."));
		return montar(u, rotacao.novoToken());
	}

	/** Troca a senha (exige a senha atual) e encerra todas as sessões do usuário. */
	public void alterarSenha(Long usuarioId, String senhaAtual, String novaSenha) {
		Usuario u = usuarios.findById(usuarioId)
				.orElseThrow(() -> new NaoAutenticadoException("Sessão inválida. Faça login novamente."));
		if (!encoder.matches(senhaAtual, u.getSenhaHash())) {
			throw new RequisicaoInvalidaException("A senha atual está incorreta.");
		}
		if (encoder.matches(novaSenha, u.getSenhaHash())) {
			throw new RequisicaoInvalidaException("A nova senha deve ser diferente da atual.");
		}
		u.setSenhaHash(encoder.encode(novaSenha));
		usuarios.save(u);
		refreshTokens.revogarTodosDoUsuario(u.getId());
		eventos.senhaAlterada(u.getEmail(), u.getPapel().name());
	}

	public void logout(String refreshToken) {
		refreshTokens.revogar(refreshToken);
	}

	private TokenResponse montar(Usuario u, String refreshToken) {
		return new TokenResponse(jwt.gerarAccessToken(u), refreshToken, "Bearer", jwt.getTtlSegundos(),
				UsuarioResponse.de(u));
	}

	/** Registra a falha e devolve true se ela causou o bloqueio da conta. */
	private boolean registrarFalha(Usuario u) {
		boolean bloqueou = false;
		int falhas = u.getTentativasFalhas() + 1;
		if (falhas >= maxFalhas) {
			u.setBloqueadoAte(Instant.now().plusSeconds(bloqueioMinutos * 60));
			falhas = 0;
			bloqueou = true;
		}
		u.setTentativasFalhas(falhas);
		usuarios.save(u);
		return bloqueou;
	}
}

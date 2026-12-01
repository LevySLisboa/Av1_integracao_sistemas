package com.example.demo.services;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.demo.exception.ApiException;
import com.example.demo.exception.NaoAutenticadoException;
import com.example.demo.models.entity.RefreshToken;
import com.example.demo.models.repository.RefreshTokens;

/**
 * Refresh token opaco (256 bits aleatórios). No banco fica só o SHA-256.
 * A cada uso ele é ROTACIONADO (o antigo é revogado e um novo é emitido).
 * Se um token já revogado for apresentado de novo (possível roubo), todos os
 * tokens do usuário são revogados.
 */
@Service
public class RefreshTokenService {

	public record Rotacao(Long usuarioId, String novoToken) {
	}

	private final RefreshTokens repo;
	private final SecureRandom random = new SecureRandom();
	private final long ttlDias;

	public RefreshTokenService(RefreshTokens repo, @Value("${app.jwt.refresh-ttl-dias:7}") long ttlDias) {
		this.repo = repo;
		this.ttlDias = ttlDias;
	}

	@Transactional
	public String emitir(Long usuarioId) {
		repo.deleteByExpiraEmBefore(Instant.now());
		return criar(usuarioId);
	}

	@Transactional(noRollbackFor = ApiException.class)
	public Rotacao rotacionar(String valorBruto) {
		RefreshToken atual = repo.findByTokenHash(hash(valorBruto))
				.orElseThrow(() -> new NaoAutenticadoException("Sessão inválida. Faça login novamente."));

		if (atual.getRevogadoEm() != null) {
			revogarTodos(atual.getUsuarioId()); // reuso de token já usado: derruba tudo
			throw new NaoAutenticadoException("Sessão inválida. Faça login novamente.");
		}
		if (atual.getExpiraEm().isBefore(Instant.now())) {
			throw new NaoAutenticadoException("Sessão expirada. Faça login novamente.");
		}
		atual.setRevogadoEm(Instant.now());
		repo.save(atual);
		return new Rotacao(atual.getUsuarioId(), criar(atual.getUsuarioId()));
	}

	/** Logout: revoga o token informado (silencioso se não existir). */
	@Transactional
	public void revogar(String valorBruto) {
		Optional<RefreshToken> opt = repo.findByTokenHash(hash(valorBruto));
		opt.ifPresent(t -> {
			if (t.getRevogadoEm() == null) {
				t.setRevogadoEm(Instant.now());
				repo.save(t);
			}
		});
	}

	/** Encerra todas as sessões do usuário (ex.: depois de trocar a senha). */
	@Transactional
	public void revogarTodosDoUsuario(Long usuarioId) {
		revogarTodos(usuarioId);
	}

	private void revogarTodos(Long usuarioId) {
		Instant agora = Instant.now();
		for (RefreshToken t : repo.findByUsuarioIdAndRevogadoEmIsNull(usuarioId)) {
			t.setRevogadoEm(agora);
			repo.save(t);
		}
	}

	private String criar(Long usuarioId) {
		byte[] bytes = new byte[32];
		random.nextBytes(bytes);
		String valor = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		repo.save(new RefreshToken(usuarioId, hash(valor), Instant.now().plus(ttlDias, ChronoUnit.DAYS)));
		return valor;
	}

	private static String hash(String valor) {
		try {
			MessageDigest md = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(md.digest(valor.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}

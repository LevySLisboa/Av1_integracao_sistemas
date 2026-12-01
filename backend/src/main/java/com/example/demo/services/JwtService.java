package com.example.demo.services;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.example.demo.models.entity.Usuario;

/** Emite o access token (JWT de vida curta) com os dados necessários para autorizar sem consultar o banco. */
@Service
public class JwtService {

	private final JwtEncoder encoder;
	private final String emissor;
	private final long ttlMinutos;

	public JwtService(JwtEncoder encoder, @Value("${app.jwt.issuer:provas-api}") String emissor,
			@Value("${app.jwt.access-ttl-minutos:15}") long ttlMinutos) {
		this.encoder = encoder;
		this.emissor = emissor;
		this.ttlMinutos = ttlMinutos;
	}

	public long getTtlSegundos() {
		return ttlMinutos * 60;
	}

	public String gerarAccessToken(Usuario u) {
		Instant agora = Instant.now();
		JwtClaimsSet.Builder claims = JwtClaimsSet.builder()
				.issuer(emissor)
				.issuedAt(agora)
				.expiresAt(agora.plus(ttlMinutos, ChronoUnit.MINUTES))
				.subject(String.valueOf(u.getId()))
				.claim("email", u.getEmail())
				.claim("nome", u.getNome())
				.claim("papel", u.getPapel().name());
		if (u.getMatricula() != null) {
			claims.claim("matricula", u.getMatricula());
		}
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
	}
}

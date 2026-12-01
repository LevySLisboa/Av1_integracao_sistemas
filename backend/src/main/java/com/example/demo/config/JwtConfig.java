package com.example.demo.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** JWT assinado com HMAC-SHA256 (HS256) usando o segredo JWT_SECRET. */
@Configuration
public class JwtConfig {

	@Bean
	public SecretKey jwtKey(@Value("${app.jwt.secret:}") String segredo) {
		byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException(
					"Defina JWT_SECRET com no mínimo 32 caracteres (gere com: openssl rand -hex 32).");
		}
		return new SecretKeySpec(bytes, "HmacSHA256");
	}

	@Bean
	public JwtEncoder jwtEncoder(SecretKey jwtKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtKey));
	}

	@Bean
	public JwtDecoder jwtDecoder(SecretKey jwtKey, @Value("${app.jwt.issuer:provas-api}") String emissor) {
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtKey).macAlgorithm(MacAlgorithm.HS256).build();
		// valida assinatura, expiração e o emissor (iss)
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emissor));
		return decoder;
	}
}

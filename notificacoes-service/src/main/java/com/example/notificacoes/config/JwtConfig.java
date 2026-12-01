package com.example.notificacoes.config;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/** Este serviço só VALIDA o JWT emitido pela API de provas (HS256, mesmo segredo e mesmo emissor). */
@Configuration
public class JwtConfig {

	@Bean
	public JwtDecoder jwtDecoder(@Value("${app.jwt.secret:}") String segredo,
			@Value("${app.jwt.issuer:provas-api}") String emissor) {
		byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
		if (bytes.length < 32) {
			throw new IllegalStateException(
					"Defina JWT_SECRET (o mesmo da API de provas) com no mínimo 32 caracteres.");
		}
		SecretKey chave = new SecretKeySpec(bytes, "HmacSHA256");
		NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();
		decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(emissor));
		return decoder;
	}
}

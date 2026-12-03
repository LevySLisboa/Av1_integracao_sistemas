package com.example.notificacoes.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.example.notificacoes.security.JsonErro;
import com.example.notificacoes.web.AuditoriaController;

/** API stateless protegida por JWT (Bearer). O perfil vem da claim "papel" do token. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.origens:http://localhost:5173}") String origens) {
		CorsConfiguration cfg = new CorsConfiguration();
		cfg.setAllowedOrigins(Arrays.stream(origens.split(",")).map(String::trim).filter(o -> !o.isEmpty()).toList());
		cfg.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
		cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
		cfg.setExposedHeaders(List.of(AuditoriaController.CABECALHO_PROXIMA_PAGINA));
		cfg.setAllowCredentials(false);
		cfg.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
		fonte.registerCorsConfiguration("/**", cfg);
		return fonte;
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		AuthenticationEntryPoint semAutenticacao = (req, res, ex) -> JsonErro.escrever(res, 401, "Unauthorized",
				"Token ausente, inválido ou expirado. Faça login na API de provas e envie Authorization: Bearer <token>.");
		AccessDeniedHandler semPermissao = (req, res, ex) -> JsonErro.escrever(res, 403, "Forbidden",
				"Acesso negado: seu perfil não tem permissão para este recurso.");

		Converter<Jwt, AbstractAuthenticationToken> conversor = jwt -> {
			String papel = jwt.getClaimAsString("papel");
			return new JwtAuthenticationToken(jwt,
					papel == null ? List.of() : List.of(new SimpleGrantedAuthority("ROLE_" + papel)));
		};

		http
			.cors(Customizer.withDefaults())
			.csrf(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
				.requestMatchers("/saude").permitAll()
				// serviço-a-serviço: protegido pela chave X-Internal-Key, conferida no controller
				.requestMatchers(HttpMethod.POST, "/interno/eventos").permitAll()
				.requestMatchers("/auditoria/**").hasRole("ADMIN")
				.anyRequest().authenticated())
			.oauth2ResourceServer(o -> o
				.jwt(j -> j.jwtAuthenticationConverter(conversor))
				.authenticationEntryPoint(semAutenticacao)
				.accessDeniedHandler(semPermissao))
			.exceptionHandling(e -> e
				.authenticationEntryPoint(semAutenticacao)
				.accessDeniedHandler(semPermissao));

		return http.build();
	}
}

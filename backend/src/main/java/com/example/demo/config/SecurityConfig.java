package com.example.demo.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import com.example.demo.models.entity.Papel;
import com.example.demo.security.JsonErro;
import com.example.demo.security.RateLimitFilter;
import com.example.demo.security.UsuarioPrincipal;

/**
 * API stateless: cada requisição traz o access token JWT em "Authorization: Bearer ...".
 * Sem sessão e sem cookie de autenticação, por isso não há CSRF a proteger.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	/** Só as origens listadas em CORS_ORIGINS (o front) podem chamar a API pelo navegador. */
	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${app.cors.origens:http://localhost:5173}") String origens) {
		CorsConfiguration cfg = new CorsConfiguration();
		cfg.setAllowedOrigins(Arrays.stream(origens.split(",")).map(String::trim).filter(o -> !o.isEmpty()).toList());
		cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
		cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
		cfg.setExposedHeaders(List.of("Retry-After"));
		cfg.setAllowCredentials(false);
		cfg.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource fonte = new UrlBasedCorsConfigurationSource();
		fonte.registerCorsConfiguration("/**", cfg);
		return fonte;
	}

	@Bean
	public SecurityFilterChain filterChain(HttpSecurity http,
			@Value("${app.ratelimit.auth-por-minuto:10}") int authPorMinuto,
			@Value("${app.ratelimit.geral-por-minuto:120}") int geralPorMinuto) throws Exception {

		RateLimitFilter rateLimit = new RateLimitFilter(authPorMinuto, geralPorMinuto);

		// 401: token ausente, inválido ou expirado
		AuthenticationEntryPoint semAutenticacao = (req, res, ex) -> JsonErro.escrever(res, 401, "Unauthorized",
				"Autenticação necessária. Faça login em POST /auth/login e envie o header Authorization: Bearer <token>.");
		// 403: autenticado, mas sem permissão
		AccessDeniedHandler semPermissao = (req, res, ex) -> JsonErro.escrever(res, 403, "Forbidden",
				"Acesso negado: seu perfil não tem permissão para este recurso.");

		// Converte o JWT validado em um usuário autenticado (mesmo UsuarioPrincipal usado nos controllers)
		Converter<Jwt, AbstractAuthenticationToken> conversor = jwt -> {
			try {
				Papel papel = Papel.valueOf(jwt.getClaimAsString("papel"));
				UsuarioPrincipal principal = new UsuarioPrincipal(Long.valueOf(jwt.getSubject()),
						jwt.getClaimAsString("email"), jwt.getClaimAsString("nome"), papel,
						jwt.getClaimAsString("matricula"));
				return UsernamePasswordAuthenticationToken.authenticated(principal, jwt,
						List.of(new SimpleGrantedAuthority("ROLE_" + papel.name())));
			} catch (RuntimeException e) {
				throw new InvalidBearerTokenException("Token com dados inválidos.", e);
			}
		};

		http
			.cors(Customizer.withDefaults())
			.csrf(AbstractHttpConfigurer::disable)
			.httpBasic(AbstractHttpConfigurer::disable)
			.formLogin(AbstractHttpConfigurer::disable)
			.logout(AbstractHttpConfigurer::disable)
			.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.addFilterAfter(rateLimit, CorsFilter.class)

			.authorizeHttpRequests(auth -> auth
				// públicos: login, renovação e logout (este recebe o refresh token no corpo)
				.requestMatchers("/auth/login", "/auth/refresh", "/auth/logout").permitAll()
				.requestMatchers("/auth/me").authenticated()

				// gestão de contas: só ADMIN
				.requestMatchers("/usuarios/**").hasRole("ADMIN")

				// integração com API externa
				.requestMatchers(HttpMethod.GET, "/integracao/provas/**").hasAnyRole("ADMIN", "PROFESSOR", "ALUNO")
				.requestMatchers("/integracao/**").hasAnyRole("ADMIN", "PROFESSOR")

				// alunos
				.requestMatchers(HttpMethod.GET, "/alunos", "/alunos/").hasAnyRole("ADMIN", "PROFESSOR")
				.requestMatchers(HttpMethod.GET, "/alunos/**").hasAnyRole("ADMIN", "PROFESSOR", "ALUNO")
				.requestMatchers("/alunos/**").hasRole("ADMIN")

				// professores
				.requestMatchers(HttpMethod.GET, "/professor/**").hasAnyRole("ADMIN", "PROFESSOR", "ALUNO")
				.requestMatchers("/professor/**").hasRole("ADMIN")

				// provas
				.requestMatchers(HttpMethod.GET, "/provas/**").hasAnyRole("ADMIN", "PROFESSOR", "ALUNO")
				.requestMatchers("/provas/**").hasAnyRole("ADMIN", "PROFESSOR")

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

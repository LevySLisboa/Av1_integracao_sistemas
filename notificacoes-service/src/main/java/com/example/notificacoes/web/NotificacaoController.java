package com.example.notificacoes.web;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.notificacoes.model.Notificacao;
import com.example.notificacoes.repository.Notificacoes;

/** Notificações do usuário do token (JWT). O destinatário é "PAPEL:matrícula", lido das claims do token. */
@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

	private final Notificacoes repo;

	public NotificacaoController(Notificacoes repo) {
		this.repo = repo;
	}

	private static String destinatario(Jwt jwt) {
		String papel = jwt.getClaimAsString("papel");
		String matricula = jwt.getClaimAsString("matricula");
		return papel == null || matricula == null ? null : papel + ":" + matricula;
	}

	@GetMapping({ "", "/" })
	public List<NotificacaoResponse> minhas(@AuthenticationPrincipal Jwt jwt) {
		String d = destinatario(jwt);
		if (d == null) {
			return List.of(); // ex.: admin não tem matrícula
		}
		return repo.findTop50ByDestinatarioOrderByCriadaEmDesc(d).stream().map(NotificacaoResponse::de).toList();
	}

	@PostMapping("/{id}/lida")
	public ResponseEntity<NotificacaoResponse> marcarLida(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
		String d = destinatario(jwt);
		Notificacao n = (d == null ? java.util.Optional.<Notificacao>empty() : repo.findByIdAndDestinatario(id, d))
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Não existe notificação com esse id"));
		n.setLida(true);
		return ResponseEntity.ok(NotificacaoResponse.de(repo.save(n)));
	}

	@PostMapping("/lidas")
	public ResponseEntity<Map<String, Integer>> marcarTodasLidas(@AuthenticationPrincipal Jwt jwt) {
		String d = destinatario(jwt);
		List<Notificacao> pendentes = d == null ? List.of() : repo.findByDestinatarioAndLidaFalse(d);
		pendentes.forEach(n -> n.setLida(true));
		repo.saveAll(pendentes);
		return ResponseEntity.ok(Map.of("marcadas", pendentes.size()));
	}
}

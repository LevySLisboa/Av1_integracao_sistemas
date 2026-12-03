package com.example.notificacoes.web;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.notificacoes.repository.EventosAuditoria;

/** Trilha de auditoria. Só ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/auditoria")
public class AuditoriaController {
	public static final String CABECALHO_PROXIMA_PAGINA = "X-Has-Next-Page";

	private final EventosAuditoria repo;

	public AuditoriaController(EventosAuditoria repo) {
		this.repo = repo;
	}

	@GetMapping({ "", "/" })
	public ResponseEntity<List<AuditoriaResponse>> listar(@RequestParam(defaultValue = "200") int limite,
			@RequestParam(required = false) String tipo,
			@RequestParam(defaultValue = "0") int pagina) {
		int quantidade = Math.max(1, Math.min(limite, 500));
		var pedido = PageRequest.of(Math.max(0, pagina), quantidade, Sort.by(Sort.Direction.DESC, "ocorridoEm", "id"));
		var eventos = tipo == null || tipo.isBlank()
				? repo.findAll(pedido)
				: repo.findByTipo(tipo.strip(), pedido);
		return ResponseEntity.ok()
				.header(CABECALHO_PROXIMA_PAGINA, Boolean.toString(eventos.hasNext()))
				.body(eventos.map(AuditoriaResponse::de).getContent());
	}
}

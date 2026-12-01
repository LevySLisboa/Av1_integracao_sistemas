package com.example.notificacoes.web;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.notificacoes.repository.EventosAuditoria;

/** Trilha de auditoria. Só ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/auditoria")
public class AuditoriaController {

	private final EventosAuditoria repo;

	public AuditoriaController(EventosAuditoria repo) {
		this.repo = repo;
	}

	@GetMapping({ "", "/" })
	public List<AuditoriaResponse> listar(@RequestParam(defaultValue = "200") int limite) {
		int quantidade = Math.max(1, Math.min(limite, 500));
		return repo.findAll(PageRequest.of(0, quantidade, Sort.by(Sort.Direction.DESC, "ocorridoEm"))).getContent()
				.stream().map(AuditoriaResponse::de).toList();
	}
}

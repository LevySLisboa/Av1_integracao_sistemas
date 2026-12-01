package com.example.notificacoes.service;

import java.time.Instant;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.notificacoes.messaging.EventoJson;
import com.example.notificacoes.model.EventoAuditoria;
import com.example.notificacoes.repository.EventosAuditoria;

/** Guarda cada evento uma única vez (idempotente por eventoId). */
@Service
public class AuditoriaService {

	private static final Logger log = LoggerFactory.getLogger(AuditoriaService.class);

	private final EventosAuditoria repo;

	public AuditoriaService(EventosAuditoria repo) {
		this.repo = repo;
	}

	@Transactional
	public void registrar(String topico, Map<String, String> ev) {
		String eventoId = ev.get("eventoId");
		String tipo = ev.get("tipo");
		String ocorridoEm = ev.get("ocorridoEm");
		if (eventoId == null || tipo == null || ocorridoEm == null) {
			throw new IllegalArgumentException("Evento sem eventoId, tipo ou ocorridoEm.");
		}
		if (repo.existsByEventoId(eventoId)) {
			log.debug("Evento {} já auditado, ignorando a reentrega.", eventoId);
			return;
		}
		repo.save(new EventoAuditoria(eventoId, tipo, topico, ev.getOrDefault("ator", "sistema"),
				ev.getOrDefault("resumo", ""), Instant.parse(ocorridoEm), limitar(EventoJson.escrever(ev), 4000)));
	}

	private String limitar(String texto, int max) {
		return texto.length() <= max ? texto : texto.substring(0, max);
	}
}

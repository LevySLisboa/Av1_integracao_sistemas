package com.example.notificacoes.web;

import com.example.notificacoes.model.EventoAuditoria;

public record AuditoriaResponse(Long id, String eventoId, String tipo, String topico, String ator, String resumo,
		String ocorridoEm) {

	public static AuditoriaResponse de(EventoAuditoria e) {
		return new AuditoriaResponse(e.getId(), e.getEventoId(), e.getTipo(), e.getTopico(), e.getAtor(),
				e.getResumo(), e.getOcorridoEm().toString());
	}
}

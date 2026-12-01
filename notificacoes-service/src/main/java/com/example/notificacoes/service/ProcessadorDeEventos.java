package com.example.notificacoes.service;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.example.notificacoes.messaging.Topicos;

/** Lógica compartilhada pelos dois canais de entrada: Kafka e HTTP (POST /interno/eventos). */
@Component
public class ProcessadorDeEventos {

	private final AuditoriaService auditoria;
	private final NotificacaoService notificacoes;

	public ProcessadorDeEventos(AuditoriaService auditoria, NotificacaoService notificacoes) {
		this.auditoria = auditoria;
		this.notificacoes = notificacoes;
	}

	public void auditar(String topico, Map<String, String> evento) {
		auditoria.registrar(topico, evento);
	}

	public void notificar(Map<String, String> evento) {
		notificacoes.processar(evento);
	}

	/** Entrada por HTTP: o tópico é deduzido do tipo do evento. */
	public void processar(Map<String, String> evento) {
		String tipo = evento.get("tipo");
		if (tipo == null) {
			throw new IllegalArgumentException("Evento sem tipo.");
		}
		boolean deProva = tipo.startsWith("PROVA_");
		auditar(deProva ? Topicos.PROVAS : Topicos.AUTH, evento);
		if (deProva) {
			notificar(evento);
		}
	}
}

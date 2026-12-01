package com.example.demo.messaging;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/** EVENTOS_TRANSPORTE=none (padrão): a API roda sozinha e os eventos são descartados. */
@Service
@ConditionalOnProperty(name = "app.eventos.transporte", havingValue = "none", matchIfMissing = true)
public class NoopEventoPublisher implements EventoPublisher {

	private static final Logger log = LoggerFactory.getLogger(NoopEventoPublisher.class);

	@Override
	public void publicar(String topico, String chave, Map<String, String> evento) {
		log.debug("Evento {} descartado (EVENTOS_TRANSPORTE=none)", evento.get("tipo"));
	}
}

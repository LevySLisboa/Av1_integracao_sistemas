package com.example.demo.messaging;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

/** Publica no Kafka. O envio é assíncrono: uma falha é registrada em log e não derruba a requisição. */
@Service
@ConditionalOnProperty(name = "app.eventos.transporte", havingValue = "kafka")
public class KafkaEventoPublisher implements EventoPublisher {

	private static final Logger log = LoggerFactory.getLogger(KafkaEventoPublisher.class);

	private final KafkaTemplate<String, String> kafka;

	public KafkaEventoPublisher(KafkaTemplate<String, String> kafka) {
		this.kafka = kafka;
	}

	@Override
	public void publicar(String topico, String chave, Map<String, String> evento) {
		kafka.send(topico, chave, EventoJson.escrever(evento)).whenComplete((resultado, erro) -> {
			if (erro != null) {
				log.error("Falha ao publicar {} em {}: {}", evento.get("tipo"), topico, erro.getMessage());
			} else {
				log.debug("Publicado {} em {} (partição {}, offset {})", evento.get("tipo"), topico,
						resultado.getRecordMetadata().partition(), resultado.getRecordMetadata().offset());
			}
		});
	}
}

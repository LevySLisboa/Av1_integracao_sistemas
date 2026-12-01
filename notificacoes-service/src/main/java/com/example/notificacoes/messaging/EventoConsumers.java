package com.example.notificacoes.messaging;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.example.notificacoes.service.ProcessadorDeEventos;

/**
 * Consumidores Kafka (KAFKA_ENABLED=true). Cada um tem o seu consumer group, então recebem todas as
 * mensagens e processam de forma independente. Mensagem que falha 3 vezes vai para "<tópico>.DLT".
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class EventoConsumers {

	private final ProcessadorDeEventos processador;

	public EventoConsumers(ProcessadorDeEventos processador) {
		this.processador = processador;
	}

	@KafkaListener(topics = { Topicos.PROVAS, Topicos.AUTH }, groupId = Topicos.GRUPO_AUDITORIA)
	public void auditoria(ConsumerRecord<String, String> registro) {
		processador.auditar(registro.topic(), EventoJson.ler(registro.value()));
	}

	@KafkaListener(topics = Topicos.PROVAS, groupId = Topicos.GRUPO_NOTIFICACOES)
	public void notificacoes(ConsumerRecord<String, String> registro) {
		processador.notificar(EventoJson.ler(registro.value()));
	}
}

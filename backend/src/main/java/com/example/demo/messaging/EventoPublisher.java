package com.example.demo.messaging;

import java.util.Map;

/** Porta de saída dos eventos. Implementações: Kafka (assíncrona) ou local (síncrona, sem broker). */
public interface EventoPublisher {

	void publicar(String topico, String chave, Map<String, String> evento);
}

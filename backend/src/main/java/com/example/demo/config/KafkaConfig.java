package com.example.demo.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;

import com.example.demo.messaging.Topicos;

/**
 * Lado PRODUTOR do Kafka (só vale com EVENTOS_TRANSPORTE=kafka). Os consumidores ficam no
 * serviço de notificações. Mensagens são texto JSON.
 */
@Configuration
@ConditionalOnProperty(name = "app.eventos.transporte", havingValue = "kafka")
public class KafkaConfig {

	@Bean
	public KafkaAdmin kafkaAdmin(@Value("${app.kafka.bootstrap-servers}") String servidores) {
		KafkaAdmin admin = new KafkaAdmin(Map.<String, Object>of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, servidores));
		admin.setFatalIfBrokerNotAvailable(false); // a API sobe mesmo se o Kafka demorar
		return admin;
	}

	@Bean
	public NewTopic topicoProvas(@Value("${app.kafka.particoes:3}") int particoes) {
		return TopicBuilder.name(Topicos.PROVAS).partitions(particoes).replicas(1).build();
	}

	@Bean
	public NewTopic topicoAuth(@Value("${app.kafka.particoes:3}") int particoes) {
		return TopicBuilder.name(Topicos.AUTH).partitions(particoes).replicas(1).build();
	}

	@Bean
	public ProducerFactory<String, String> producerFactory(@Value("${app.kafka.bootstrap-servers}") String servidores) {
		Map<String, Object> cfg = new HashMap<>();
		cfg.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, servidores);
		cfg.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		cfg.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		cfg.put(ProducerConfig.ACKS_CONFIG, "all"); // espera confirmação do broker
		cfg.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true); // sem duplicatas por retentativa
		// Se o Kafka estiver fora do ar, o envio falha rápido em vez de travar a requisição HTTP
		cfg.put(ProducerConfig.MAX_BLOCK_MS_CONFIG, 3000);
		cfg.put(ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG, 3000);
		cfg.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 6000);
		return new DefaultKafkaProducerFactory<>(cfg);
	}

	@Bean
	public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
		return new KafkaTemplate<>(producerFactory);
	}
}

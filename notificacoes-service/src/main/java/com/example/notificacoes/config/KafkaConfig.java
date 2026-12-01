package com.example.notificacoes.config;

import java.util.HashMap;
import java.util.Map;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

import com.example.notificacoes.messaging.Topicos;

/** Lado CONSUMIDOR do Kafka (só vale com KAFKA_ENABLED=true). */
@Configuration
@EnableKafka
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaConfig {

	@Bean
	public KafkaAdmin kafkaAdmin(@Value("${app.kafka.bootstrap-servers}") String servidores) {
		KafkaAdmin admin = new KafkaAdmin(Map.<String, Object>of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, servidores));
		admin.setFatalIfBrokerNotAvailable(false); // o serviço sobe mesmo se o Kafka demorar
		return admin;
	}

	/** Tópicos de mensagens com defeito (dead-letter). Os tópicos principais são criados pela API de provas. */
	@Bean
	public NewTopic topicoProvasDlt() {
		return TopicBuilder.name(Topicos.PROVAS + ".DLT").partitions(1).replicas(1).build();
	}

	@Bean
	public NewTopic topicoAuthDlt() {
		return TopicBuilder.name(Topicos.AUTH + ".DLT").partitions(1).replicas(1).build();
	}

	@Bean
	public ConsumerFactory<String, String> consumerFactory(@Value("${app.kafka.bootstrap-servers}") String servidores) {
		Map<String, Object> cfg = new HashMap<>();
		cfg.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, servidores);
		cfg.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
		cfg.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
		cfg.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest"); // grupo novo lê o histórico
		cfg.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false); // o offset só avança depois de processar
		return new DefaultKafkaConsumerFactory<>(cfg);
	}

	/** Produtor usado só para enviar mensagens com defeito ao tópico .DLT. */
	@Bean
	public ProducerFactory<String, String> producerFactory(@Value("${app.kafka.bootstrap-servers}") String servidores) {
		Map<String, Object> cfg = new HashMap<>();
		cfg.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, servidores);
		cfg.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		cfg.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
		return new DefaultKafkaProducerFactory<>(cfg);
	}

	@Bean
	public KafkaTemplate<String, String> kafkaTemplate(ProducerFactory<String, String> producerFactory) {
		return new KafkaTemplate<>(producerFactory);
	}

	/** Até 3 novas tentativas (1 s entre elas); depois a mensagem vai para o tópico <nome>.DLT. */
	@Bean
	public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
		DeadLetterPublishingRecoverer recuperador = new DeadLetterPublishingRecoverer(template,
				(registro, erro) -> new TopicPartition(registro.topic() + ".DLT", -1));
		return new DefaultErrorHandler(recuperador, new FixedBackOff(1000L, 3));
	}

	@Bean
	public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
			ConsumerFactory<String, String> consumerFactory, DefaultErrorHandler kafkaErrorHandler) {
		ConcurrentKafkaListenerContainerFactory<String, String> fabrica = new ConcurrentKafkaListenerContainerFactory<>();
		fabrica.setConsumerFactory(consumerFactory);
		fabrica.setCommonErrorHandler(kafkaErrorHandler);
		return fabrica;
	}
}

package com.example.demo.messaging;

import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Entrega o evento ao serviço de notificações por HTTP (POST /interno/eventos), autenticado por uma
 * chave compartilhada entre os dois serviços. Não precisa de broker, então serve para o deploy gratuito.
 * O envio é assíncrono e "melhor esforço": uma falha vai para o log e não derruba a requisição do usuário.
 */
@Service
@ConditionalOnProperty(name = "app.eventos.transporte", havingValue = "http")
public class HttpEventoPublisher implements EventoPublisher {

	private static final Logger log = LoggerFactory.getLogger(HttpEventoPublisher.class);

	private final RestClient http;
	private final String url;
	private final String chave;
	private static final int TENTATIVAS = 4;
	private static final long ESPERA_MS = 10_000L; // 10 s, 20 s, 30 s: cobre o "acordar" do plano gratuito
	private final ExecutorService executor = Executors.newFixedThreadPool(4);

	public HttpEventoPublisher(RestClient restClientExterno, @Value("${app.eventos.http-url}") String url,
			@Value("${app.eventos.chave-interna:}") String chave) {
		if (chave == null || chave.length() < 16) {
			throw new IllegalStateException("EVENTOS_TRANSPORTE=http exige INTERNAL_API_KEY com 16+ caracteres.");
		}
		this.http = restClientExterno;
		this.url = url.replaceAll("/+$", "") + "/interno/eventos";
		this.chave = chave;
	}

	@Override
	public void publicar(String topico, String chaveMensagem, Map<String, String> evento) {
		executor.submit(() -> entregar(evento));
	}

	/** Tenta até 4 vezes, com espera crescente. O serviço de notificações ignora duplicatas (eventoId). */
	private void entregar(Map<String, String> evento) {
		for (int tentativa = 1; tentativa <= TENTATIVAS; tentativa++) {
			try {
				http.post().uri(url).header("X-Internal-Key", chave).contentType(MediaType.APPLICATION_JSON)
						.body(evento).retrieve().toBodilessEntity();
				log.debug("Evento {} entregue ao serviço de notificações", evento.get("tipo"));
				return;
			} catch (RestClientException e) {
				if (tentativa == TENTATIVAS) {
					log.error("Evento {} NÃO entregue após {} tentativas: {}", evento.get("tipo"), TENTATIVAS,
							e.getMessage());
					return;
				}
				log.warn("Entrega de {} falhou (tentativa {}/{}): {}", evento.get("tipo"), tentativa, TENTATIVAS,
						e.getMessage());
				try {
					Thread.sleep(ESPERA_MS * tentativa);
				} catch (InterruptedException ie) {
					Thread.currentThread().interrupt();
					return;
				}
			}
		}
	}
}

package com.example.notificacoes.web;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Erros em JSON no mesmo formato da API de provas: {timestamp, status, erro, mensagem}. */
@RestControllerAdvice
public class ErroHandler {

	private static final Logger log = LoggerFactory.getLogger(ErroHandler.class);

	@ExceptionHandler({ IllegalArgumentException.class, HttpMessageNotReadableException.class })
	public ResponseEntity<Map<String, Object>> tratarRequisicaoInvalida(Exception e) {
		return resposta(HttpStatus.BAD_REQUEST, "Evento ou requisição inválida.");
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String, Object>> tratarGenerico(Exception e) {
		if (e instanceof ErrorResponse er) { // inclui ResponseStatusException e os erros padrão do MVC
			String detalhe = er.getStatusCode().value() == 404 ? "Recurso não encontrado." : er.getBody().getDetail();
			return resposta(er.getStatusCode(), detalhe);
		}
		log.error("Erro inesperado", e);
		return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do servidor.");
	}

	private ResponseEntity<Map<String, Object>> resposta(HttpStatusCode status, String mensagem) {
		Map<String, Object> corpo = new LinkedHashMap<>();
		corpo.put("timestamp", Instant.now().toString());
		corpo.put("status", status.value());
		HttpStatus hs = HttpStatus.resolve(status.value());
		corpo.put("erro", hs != null ? hs.getReasonPhrase() : "Erro");
		corpo.put("mensagem", mensagem);
		return ResponseEntity.status(status).body(corpo);
	}
}

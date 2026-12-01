package com.example.notificacoes.web;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.notificacoes.service.ProcessadorDeEventos;

/**
 * Entrada de eventos por HTTP, chamada pela API de provas (comunicação serviço-a-serviço).
 * Autenticada por uma chave compartilhada no header X-Internal-Key (comparação em tempo constante).
 */
@RestController
@RequestMapping("/interno")
public class EventoInternoController {

	private final ProcessadorDeEventos processador;
	private final byte[] chave;

	public EventoInternoController(ProcessadorDeEventos processador, @Value("${app.interno.chave:}") String chave) {
		this.processador = processador;
		this.chave = chave.getBytes(StandardCharsets.UTF_8);
	}

	@PostMapping("/eventos")
	public ResponseEntity<Map<String, String>> receber(
			@RequestHeader(value = "X-Internal-Key", required = false) String recebida,
			@RequestBody Map<String, String> evento) {
		if (chave.length < 16) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "INTERNAL_API_KEY não configurada.");
		}
		if (recebida == null || !MessageDigest.isEqual(chave, recebida.getBytes(StandardCharsets.UTF_8))) {
			throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Chave interna inválida.");
		}
		processador.processar(evento);
		return ResponseEntity.accepted().body(Map.of("status", "processado"));
	}
}

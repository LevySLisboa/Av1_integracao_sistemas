package com.example.notificacoes.messaging;

import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import com.nimbusds.jose.util.JSONObjectUtils;

/**
 * (De)serialização dos eventos como JSON plano (chave -> texto). Usa o utilitário
 * da biblioteca Nimbus, que já está no projeto por causa do JWT.
 */
public final class EventoJson {

	private EventoJson() {
	}

	public static String escrever(Map<String, String> evento) {
		return JSONObjectUtils.toJSONString(evento);
	}

	public static Map<String, String> ler(String json) {
		try {
			Map<String, Object> bruto = JSONObjectUtils.parse(json);
			Map<String, String> evento = new LinkedHashMap<>();
			bruto.forEach((k, v) -> {
				if (v != null) {
					evento.put(k, String.valueOf(v));
				}
			});
			return evento;
		} catch (ParseException e) {
			throw new IllegalArgumentException("Evento inválido (JSON malformado).", e);
		}
	}
}

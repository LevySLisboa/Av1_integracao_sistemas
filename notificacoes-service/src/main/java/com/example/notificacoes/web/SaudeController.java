package com.example.notificacoes.web;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Verificação de saúde (usada pelo Render e pelo Docker). */
@RestController
public class SaudeController {

	@GetMapping("/saude")
	public Map<String, String> saude() {
		return Map.of("status", "ok", "servico", "notificacoes-service");
	}
}

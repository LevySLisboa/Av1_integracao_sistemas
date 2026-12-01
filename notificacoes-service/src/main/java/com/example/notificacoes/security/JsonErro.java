package com.example.notificacoes.security;

import java.io.IOException;
import java.time.Instant;

import jakarta.servlet.http.HttpServletResponse;

/** Respostas JSON de erro para os filtros de segurança (fora do MVC). */
public final class JsonErro {

	private JsonErro() {
	}

	public static void escrever(HttpServletResponse res, int status, String erro, String mensagem) throws IOException {
		res.setStatus(status);
		res.setContentType("application/json;charset=UTF-8");
		res.getWriter().write(String.format("{\"timestamp\":\"%s\",\"status\":%d,\"erro\":\"%s\",\"mensagem\":\"%s\"}",
				Instant.now(), status, esc(erro), esc(mensagem)));
	}

	private static String esc(String s) {
		return s.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}

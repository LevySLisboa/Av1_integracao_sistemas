package com.example.notificacoes.messaging;

/** Tópicos publicados pela API de provas e os consumer groups deste serviço. */
public final class Topicos {

	private Topicos() {
	}

	public static final String PROVAS = "provas.eventos";
	public static final String AUTH = "auth.eventos";

	/** Cada group recebe TODAS as mensagens e processa de forma independente. */
	public static final String GRUPO_AUDITORIA = "auditoria";
	public static final String GRUPO_NOTIFICACOES = "notificacoes";
}

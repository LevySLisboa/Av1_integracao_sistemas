package com.example.demo.messaging;

/** Nomes dos tópicos e dos consumer groups (constantes, para usar nas anotações). */
public final class Topicos {

	private Topicos() {
	}

	/** Eventos de provas (criada, atualizada, excluída). Chave da mensagem = id da prova. */
	public static final String PROVAS = "provas.eventos";

	/** Eventos de autenticação (login, falha, bloqueio, troca de senha). Chave = email. */
	public static final String AUTH = "auth.eventos";
}

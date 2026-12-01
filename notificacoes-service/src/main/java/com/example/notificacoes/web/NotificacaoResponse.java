package com.example.notificacoes.web;

import com.example.notificacoes.model.Notificacao;

public record NotificacaoResponse(Long id, String titulo, String mensagem, boolean lida, String criadaEm) {

	public static NotificacaoResponse de(Notificacao n) {
		return new NotificacaoResponse(n.getId(), n.getTitulo(), n.getMensagem(), n.isLida(), n.getCriadaEm().toString());
	}
}

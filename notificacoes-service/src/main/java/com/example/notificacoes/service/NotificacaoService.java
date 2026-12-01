package com.example.notificacoes.service;

import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.notificacoes.model.Notificacao;
import com.example.notificacoes.repository.Notificacoes;

/** Avisa o aluno quando uma prova dele é criada ou a nota muda. */
@Service
public class NotificacaoService {

	private final Notificacoes repo;

	public NotificacaoService(Notificacoes repo) {
		this.repo = repo;
	}

	@Transactional
	public void processar(Map<String, String> ev) {
		String tipo = ev.get("tipo");
		String eventoId = ev.get("eventoId");
		String matricula = ev.get("alunoMatricula");
		if (tipo == null || eventoId == null || matricula == null) {
			return;
		}

		String titulo = null;
		String mensagem = null;
		String disciplina = ev.getOrDefault("disciplina", "prova");
		if ("PROVA_CRIADA".equals(tipo)) {
			titulo = "Nova prova";
			mensagem = disciplina + " (AV" + ev.getOrDefault("av", "?") + ") foi cadastrada para você"
					+ aplicacao(ev.get("dataAplicacao")) + ".";
		} else if ("PROVA_ATUALIZADA".equals(tipo) && !Objects.equals(ev.get("nota"), ev.get("notaAnterior"))) {
			titulo = "Nota atualizada";
			mensagem = "Sua nota em " + disciplina + " agora é " + ev.getOrDefault("nota", "—") + ".";
		}
		if (titulo == null) {
			return; // este evento não gera notificação
		}

		String destinatario = "ALUNO:" + matricula;
		if (repo.existsByEventoIdAndDestinatario(eventoId, destinatario)) {
			return;
		}
		repo.save(new Notificacao(destinatario, eventoId, titulo, mensagem));
	}

	/** "2026-11-02" -> " para 02/11/2026" */
	private String aplicacao(String iso) {
		if (iso == null || iso.length() < 10) {
			return "";
		}
		return " para " + iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
	}
}

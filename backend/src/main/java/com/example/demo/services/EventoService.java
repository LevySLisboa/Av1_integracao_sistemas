package com.example.demo.services;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.example.demo.messaging.EventoPublisher;
import com.example.demo.messaging.Topicos;
import com.example.demo.models.entity.Prova;
import com.example.demo.security.UsuarioPrincipal;

/**
 * Monta e publica os eventos de domínio. Publicar é "melhor esforço": se o broker estiver fora do ar,
 * o erro vai para o log e a operação do usuário continua normalmente.
 */
@Service
public class EventoService {

	private static final Logger log = LoggerFactory.getLogger(EventoService.class);

	private final EventoPublisher publisher;

	public EventoService(EventoPublisher publisher) {
		this.publisher = publisher;
	}

	// ---------------------------------------------------------------- provas
	public void provaCriada(Prova p, UsuarioPrincipal ator) {
		Map<String, String> e = base("PROVA_CRIADA", ator.email(), ator.papel().name(),
				"Prova '" + p.getDisciplina() + "' criada para " + p.getAluno().getNome() + " por " + ator.nome());
		dadosDaProva(e, p);
		enviar(Topicos.PROVAS, String.valueOf(p.getId()), e);
	}

	public void provaAtualizada(Prova p, Double notaAnterior, UsuarioPrincipal ator) {
		String resumo = "Prova '" + p.getDisciplina() + "' de " + p.getAluno().getNome() + " atualizada por "
				+ ator.nome();
		if (notaAnterior != null && p.getNota() != null && !notaAnterior.equals(p.getNota())) {
			resumo += " (nota " + notaAnterior + " → " + p.getNota() + ")";
		}
		Map<String, String> e = base("PROVA_ATUALIZADA", ator.email(), ator.papel().name(), resumo);
		dadosDaProva(e, p);
		colocar(e, "notaAnterior", notaAnterior);
		enviar(Topicos.PROVAS, String.valueOf(p.getId()), e);
	}

	public void provaExcluida(Prova p, UsuarioPrincipal ator) {
		Map<String, String> e = base("PROVA_EXCLUIDA", ator.email(), ator.papel().name(),
				"Prova '" + p.getDisciplina() + "' de " + p.getAluno().getNome() + " excluída por " + ator.nome());
		dadosDaProva(e, p);
		enviar(Topicos.PROVAS, String.valueOf(p.getId()), e);
	}

	// ----------------------------------------------------------- autenticação
	public void loginSucesso(String email, String papel) {
		enviar(Topicos.AUTH, email, base("LOGIN_SUCESSO", email, papel, "Login realizado: " + email));
	}

	public void loginFalha(String email, String motivo) {
		String ator = limitar(email, 150);
		enviar(Topicos.AUTH, ator, base("LOGIN_FALHA", ator, "—", "Falha de login (" + motivo + "): " + ator));
	}

	public void contaBloqueada(String email) {
		enviar(Topicos.AUTH, email, base("CONTA_BLOQUEADA", email, "—", "Conta bloqueada por excesso de tentativas: " + email));
	}

	public void senhaAlterada(String email, String papel) {
		enviar(Topicos.AUTH, email, base("SENHA_ALTERADA", email, papel, "Senha alterada: " + email));
	}

	// ----------------------------------------------------------------- helpers
	private Map<String, String> base(String tipo, String ator, String papel, String resumo) {
		Map<String, String> e = new LinkedHashMap<>();
		e.put("eventoId", UUID.randomUUID().toString());
		e.put("tipo", tipo);
		e.put("ocorridoEm", Instant.now().toString());
		e.put("ator", ator);
		e.put("atorPapel", papel);
		e.put("resumo", limitar(resumo, 500));
		return e;
	}

	private void dadosDaProva(Map<String, String> e, Prova p) {
		colocar(e, "provaId", p.getId());
		colocar(e, "disciplina", p.getDisciplina());
		colocar(e, "av", p.getAv());
		colocar(e, "nota", p.getNota());
		colocar(e, "turma", p.getTurma());
		colocar(e, "dataAplicacao", p.getDataAplicacao());
		colocar(e, "alunoMatricula", p.getAluno().getMatricula());
		colocar(e, "alunoNome", p.getAluno().getNome());
		colocar(e, "professorMatricula", p.getProfessor().getMatricula());
		colocar(e, "professorNome", p.getProfessor().getNome());
	}

	private void colocar(Map<String, String> e, String chave, Object valor) {
		if (valor != null) {
			e.put(chave, String.valueOf(valor));
		}
	}

	private String limitar(String texto, int max) {
		return texto == null ? "" : texto.length() <= max ? texto : texto.substring(0, max);
	}

	private void enviar(String topico, String chave, Map<String, String> evento) {
		try {
			publisher.publicar(topico, chave, evento);
		} catch (RuntimeException ex) {
			log.error("Não foi possível publicar {}: {}", evento.get("tipo"), ex.getMessage());
		}
	}
}

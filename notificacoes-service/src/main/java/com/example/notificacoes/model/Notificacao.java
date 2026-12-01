package com.example.notificacoes.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Notificação para um destinatário no formato "PAPEL:matrícula" (ex.: "ALUNO:12026"). O papel entra na
 * chave porque aluno e professor podem ter a mesma matrícula. (evento, destinatário) é único.
 * Este serviço não consulta a tabela de usuários da outra API: identifica quem recebe pelo próprio evento.
 */
@Entity
@Table(name = "svc_notificacao", uniqueConstraints = @UniqueConstraint(columnNames = { "evento_id", "destinatario" }))
public class Notificacao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 80)
	private String destinatario;

	@Column(name = "evento_id", nullable = false, length = 64)
	private String eventoId;

	@Column(nullable = false, length = 120)
	private String titulo;

	@Column(nullable = false, length = 500)
	private String mensagem;

	@Column(nullable = false)
	private boolean lida = false;

	@Column(name = "criada_em", nullable = false)
	private Instant criadaEm = Instant.now();

	public Notificacao() {
	}

	public Notificacao(String destinatario, String eventoId, String titulo, String mensagem) {
		this.destinatario = destinatario;
		this.eventoId = eventoId;
		this.titulo = titulo;
		this.mensagem = mensagem;
	}

	public Long getId() { return id; }
	public String getDestinatario() { return destinatario; }
	public String getEventoId() { return eventoId; }
	public String getTitulo() { return titulo; }
	public String getMensagem() { return mensagem; }
	public boolean isLida() { return lida; }
	public void setLida(boolean lida) { this.lida = lida; }
	public Instant getCriadaEm() { return criadaEm; }
}

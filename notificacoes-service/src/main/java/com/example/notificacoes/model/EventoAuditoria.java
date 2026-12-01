package com.example.notificacoes.model;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Registro de auditoria de um evento. eventoId é único: reentregas são ignoradas. */
@Entity
@Table(name = "svc_evento_auditoria")
public class EventoAuditoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "evento_id", nullable = false, unique = true, length = 64)
	private String eventoId;

	@Column(nullable = false, length = 40)
	private String tipo;

	@Column(nullable = false, length = 60)
	private String topico;

	@Column(nullable = false, length = 150)
	private String ator;

	@Column(nullable = false, length = 500)
	private String resumo;

	@Column(name = "ocorrido_em", nullable = false)
	private Instant ocorridoEm;

	@Column(nullable = false, length = 4000)
	private String payload;

	public EventoAuditoria() {
	}

	public EventoAuditoria(String eventoId, String tipo, String topico, String ator, String resumo,
			Instant ocorridoEm, String payload) {
		this.eventoId = eventoId;
		this.tipo = tipo;
		this.topico = topico;
		this.ator = ator;
		this.resumo = resumo;
		this.ocorridoEm = ocorridoEm;
		this.payload = payload;
	}

	public Long getId() { return id; }
	public String getEventoId() { return eventoId; }
	public String getTipo() { return tipo; }
	public String getTopico() { return topico; }
	public String getAtor() { return ator; }
	public String getResumo() { return resumo; }
	public Instant getOcorridoEm() { return ocorridoEm; }
	public String getPayload() { return payload; }
}

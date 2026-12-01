package com.example.demo.models.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Refresh token opaco. Só o HASH (SHA-256) é guardado; o valor original vai apenas para o cliente. */
@Entity
@Table(name = "refresh_token")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "usuario_id", nullable = false)
	private Long usuarioId;

	@Column(name = "token_hash", nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(name = "expira_em", nullable = false)
	private Instant expiraEm;

	@Column(name = "criado_em", nullable = false)
	private Instant criadoEm = Instant.now();

	@Column(name = "revogado_em")
	private Instant revogadoEm;

	public RefreshToken() {
	}

	public RefreshToken(Long usuarioId, String tokenHash, Instant expiraEm) {
		this.usuarioId = usuarioId;
		this.tokenHash = tokenHash;
		this.expiraEm = expiraEm;
	}

	public Long getId() { return id; }
	public Long getUsuarioId() { return usuarioId; }
	public String getTokenHash() { return tokenHash; }
	public Instant getExpiraEm() { return expiraEm; }
	public Instant getCriadoEm() { return criadoEm; }
	public Instant getRevogadoEm() { return revogadoEm; }
	public void setRevogadoEm(Instant revogadoEm) { this.revogadoEm = revogadoEm; }
}

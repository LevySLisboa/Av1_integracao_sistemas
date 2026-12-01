package com.example.notificacoes.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificacoes.model.EventoAuditoria;

public interface EventosAuditoria extends JpaRepository<EventoAuditoria, Long> {

	boolean existsByEventoId(String eventoId);
}

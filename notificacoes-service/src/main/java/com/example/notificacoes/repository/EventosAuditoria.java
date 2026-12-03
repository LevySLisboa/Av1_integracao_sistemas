package com.example.notificacoes.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificacoes.model.EventoAuditoria;

public interface EventosAuditoria extends JpaRepository<EventoAuditoria, Long> {

	boolean existsByEventoId(String eventoId);

	Page<EventoAuditoria> findByTipo(String tipo, Pageable pagina);
}

package com.example.notificacoes.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificacoes.model.EventoAuditoria;

public interface EventosAuditoria extends JpaRepository<EventoAuditoria, Long> {

	boolean existsByEventoId(String eventoId);

	List<EventoAuditoria> findByTipo(String tipo, Pageable pagina);
}

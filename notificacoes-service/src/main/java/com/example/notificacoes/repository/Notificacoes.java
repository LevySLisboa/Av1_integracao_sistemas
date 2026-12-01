package com.example.notificacoes.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.notificacoes.model.Notificacao;

public interface Notificacoes extends JpaRepository<Notificacao, Long> {

	boolean existsByEventoIdAndDestinatario(String eventoId, String destinatario);

	List<Notificacao> findTop50ByDestinatarioOrderByCriadaEmDesc(String destinatario);

	List<Notificacao> findByDestinatarioAndLidaFalse(String destinatario);

	Optional<Notificacao> findByIdAndDestinatario(Long id, String destinatario);
}

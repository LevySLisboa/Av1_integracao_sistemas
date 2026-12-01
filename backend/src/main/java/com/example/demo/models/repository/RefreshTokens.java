package com.example.demo.models.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.demo.models.entity.RefreshToken;

public interface RefreshTokens extends JpaRepository<RefreshToken, Long> {

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	List<RefreshToken> findByUsuarioIdAndRevogadoEmIsNull(Long usuarioId);

	void deleteByExpiraEmBefore(Instant limite);
}

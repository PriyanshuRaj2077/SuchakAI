package com.suchakai.backend.repository;

import com.suchakai.backend.entity.ExplanationCacheEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExplanationCacheRepository extends JpaRepository<ExplanationCacheEntity, UUID> {

    Optional<ExplanationCacheEntity> findByCacheKey(String cacheKey);
}

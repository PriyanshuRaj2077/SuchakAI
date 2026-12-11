package com.suchakai.backend.repository;

import com.suchakai.backend.entity.SchemeEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchemeRepository extends JpaRepository<SchemeEntity, String> {

    Optional<SchemeEntity> findByIdOrSlug(String id, String slug);
}

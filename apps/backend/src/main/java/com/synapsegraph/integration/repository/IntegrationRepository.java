package com.synapsegraph.integration.repository;

import com.synapsegraph.integration.domain.Integration;
import com.synapsegraph.integration.domain.IntegrationProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface IntegrationRepository extends JpaRepository<Integration, UUID> {

    Optional<Integration> findByUserIdAndProvider(UUID userId, IntegrationProvider provider);

    List<Integration> findByUserId(UUID userId);

    List<Integration> findByProvider(IntegrationProvider provider);
}

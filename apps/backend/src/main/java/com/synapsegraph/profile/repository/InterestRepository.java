package com.synapsegraph.profile.repository;

import com.synapsegraph.profile.domain.Interest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface InterestRepository extends JpaRepository<Interest, UUID> {

    Optional<Interest> findByName(String name);

    Optional<Interest> findByNameIgnoreCase(String name);

    List<Interest> findByCategory(String category);

    List<Interest> findByIsCustomFalse();

    boolean existsByName(String name);
}

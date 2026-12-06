package com.example.georesq.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    @Override
    @EntityGraph(attributePaths = "roles")
    List<UserAccount> findAll(Sort sort);

    @EntityGraph(attributePaths = "roles")
    Optional<UserAccount> findByEmail(String email);
}

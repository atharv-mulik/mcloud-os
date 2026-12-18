package com.mcloud.auth;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface AccountRepository extends JpaRepository<Account, UUID> {

    @Query("""
            SELECT a FROM Account a
            WHERE LOWER(a.companyName) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(a.emailDomain, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY a.companyName ASC
            """)
    List<Account> searchSuggestions(@Param("q") String q, Pageable pageable);
}

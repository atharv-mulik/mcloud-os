package com.mcloud.quote;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ZonosPackageRepository extends JpaRepository<ZonosPackage, UUID> {
    Optional<ZonosPackage> findByQuoteId(UUID quoteId);
}

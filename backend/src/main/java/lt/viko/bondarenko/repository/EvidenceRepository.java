package lt.viko.bondarenko.repository;

import lt.viko.bondarenko.entity.Evidence;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvidenceRepository extends CrudRepository<Evidence, Long> {

    Optional<Evidence> findFirstByContentHashAndS3KeyIsNotNull(String contentHash);

    boolean existsByS3Key(String s3Key);

    // shared (deduplicated) objects are counted once
    @Query(value = "SELECT COALESCE(SUM(t.size_bytes), 0) FROM "
            + "(SELECT DISTINCT s3_key, size_bytes FROM evidences WHERE s3_key IS NOT NULL) t",
            nativeQuery = true)
    long sumStoredBytes();

    @Query(value = "SELECT COUNT(DISTINCT s3_key) FROM evidences WHERE s3_key IS NOT NULL", nativeQuery = true)
    long countStoredObjects();
}

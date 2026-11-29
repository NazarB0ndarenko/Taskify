package lt.viko.bondarenko.repository;

import jakarta.persistence.EntityManager;
import lt.viko.bondarenko.entity.Evidence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EvidenceRepositoryTest {

    @Autowired
    private EntityManager em;
    @Autowired
    private EvidenceRepository evidenceRepository;

    @Test
    void storedBytes_countSharedObjectsOnceAndIgnoreExternalLinks() {
        persist("a.png", 100, "hash-a");
        persist("a.png", 100, "hash-a");
        persist("b.pdf", 250, "hash-b");
        persist(null, 0, null);
        em.flush();

        assertThat(evidenceRepository.sumStoredBytes()).isEqualTo(350);
        assertThat(evidenceRepository.countStoredObjects()).isEqualTo(2);
    }

    @Test
    void emptyTable_hasNoStoredBytes() {
        assertThat(evidenceRepository.sumStoredBytes()).isZero();
        assertThat(evidenceRepository.countStoredObjects()).isZero();
    }

    @Test
    void findsStoredObjectByContentHash() {
        persist("a.png", 100, "hash-a");
        persist(null, 0, "hash-external");
        em.flush();

        assertThat(evidenceRepository.findFirstByContentHashAndS3KeyIsNotNull("hash-a"))
                .hasValueSatisfying(e -> assertThat(e.getS3Key()).isEqualTo("a.png"));
        assertThat(evidenceRepository.findFirstByContentHashAndS3KeyIsNotNull("hash-external")).isEmpty();
        assertThat(evidenceRepository.existsByS3Key("a.png")).isTrue();
        assertThat(evidenceRepository.existsByS3Key("missing.png")).isFalse();
    }

    private void persist(String key, long size, String hash) {
        Evidence evidence = new Evidence();
        evidence.setS3Key(key);
        evidence.setUrl(key == null ? "https://example.com/x.png" : "https://bucket.s3.amazonaws.com/" + key);
        evidence.setSizeBytes(size);
        evidence.setContentHash(hash);
        em.persist(evidence);
    }
}

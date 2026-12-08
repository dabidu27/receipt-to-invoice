package ro.receipt.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.receipt.backend.entity.Summary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    List<Summary> findAllByFirmIdOrderByCreatedAtDesc(Long firmId);
    Optional<Summary> findByIdAndFirmId(Long id, Long firmId);
    Optional<Summary> findByFirmIdAndIdempotencyKey(Long firmId, UUID idempotencyKey);
    Summary saveAndFlush(Summary summary);
}

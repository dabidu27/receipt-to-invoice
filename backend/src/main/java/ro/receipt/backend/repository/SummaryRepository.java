package ro.receipt.backend.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.receipt.backend.entity.Summary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    //Adding IdDesc gives a tie breaker in case there are 2 rows with the same created at
    Slice<Summary> findAllByFirmIdOrderByCreatedAtDescIdDesc(Long firmId, Pageable pageable); //Slice = pagination, Pageable packs the page and size
    Optional<Summary> findByIdAndFirmId(Long id, Long firmId);
    Optional<Summary> findByFirmIdAndIdempotencyKey(Long firmId, UUID idempotencyKey);
    Summary saveAndFlush(Summary summary);
}

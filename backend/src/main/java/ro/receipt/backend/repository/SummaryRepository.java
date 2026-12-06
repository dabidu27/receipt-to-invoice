package ro.receipt.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.entity.Summary;

import java.util.List;
import java.util.Optional;

public interface SummaryRepository extends JpaRepository<Summary, Long> {

    List<Summary> findAllByFirmIdOrderByCreatedAtDesc(Long firmId);
    Optional<Summary> findByIdAndFirmId(Long id, Long firmId);
}

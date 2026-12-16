package ro.receipt.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.receipt.backend.entity.Firm;

import java.util.Optional;

public interface FirmRepository extends JpaRepository<Firm, Long> {

    boolean existsByEmail(String email);
    boolean existsByCui(String cui);
    Optional<Firm> findByEmail(String email);

}

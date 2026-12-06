package ro.receipt.backend.service;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.repository.SummaryRepository;

import java.util.List;
import java.util.Optional;

@Service
public class SummaryService {

    private final SummaryRepository summaryRepository;

    public SummaryService(SummaryRepository summaryRepository) {
        this.summaryRepository = summaryRepository;
    }

    public List<Summary> getAllSummaries(Long firmId){
        return summaryRepository.findAllByFirmIdOrderByCreatedAtDesc(firmId);
    }

    @Transactional
    public Summary deleteSummary(Long id, Long firmId){
        Summary summary = summaryRepository.findByIdAndFirmId(id, firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        summaryRepository.delete(summary);
        return summary;
    }
}

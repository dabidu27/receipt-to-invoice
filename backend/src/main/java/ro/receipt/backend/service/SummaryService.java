package ro.receipt.backend.service;

import org.springframework.stereotype.Service;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.repository.SummaryRepository;

import java.util.List;

@Service
public class SummaryService {

    private final SummaryRepository summaryRepository;

    public SummaryService(SummaryRepository summaryRepository) {
        this.summaryRepository = summaryRepository;
    }

    public List<Summary> getAllSummaries(Long firmId){
        return summaryRepository.findAllByFirmIdOrderByCreatedAtDesc(firmId);
    }
}

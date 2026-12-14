package ro.receipt.backend.service;

import jakarta.transaction.Transactional;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.client.StorageClient;
import ro.receipt.backend.dtos.summary.PagedSummaryResponseDto;
import ro.receipt.backend.dtos.summary.SummaryResponseDto;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.repository.SummaryRepository;

import java.io.Console;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;

@Service
public class SummaryService {

    private final SummaryRepository summaryRepository;
    private final StorageClient storageClient;
    private static final Logger log = LoggerFactory.getLogger(SummaryService.class);

    public SummaryService(SummaryRepository summaryRepository, StorageClient storageClient) {
        this.summaryRepository = summaryRepository;
        this.storageClient = storageClient;
    }

    @Cacheable(value = "invoiceSummaries", key="#firmId", condition = "#page==0 && #size==20") //Cache only page 0 - it is the most shown page, and the only 1 that is always grabbed - further more, we could cache on firmId-page, so every page for each firm, but CacheEvict does not support composite keys, so we would have to evict the whole cache, for each firm, at every evict
    public PagedSummaryResponseDto getSummaries(Long firmId, int page, int size){
        Pageable pageAndSize = PageRequest.of(page, size); //Pack the page and size into a Pageable
        //Grab a "slice" from the DB - the slice packs, among other stuff, the actual data we retrive from the db (the content) and if there is more data for the next slice (hasNext)
        Slice<Summary> slice = summaryRepository.findAllByFirmIdOrderByCreatedAtDescIdDesc(firmId, pageAndSize);
        //Unpack the actual content, to create the items array (the List<SummaryResponseDto))
        List<SummaryResponseDto> summaries = slice.getContent().stream().map(s -> SummaryResponseDto.from(s)).toList();
        return new PagedSummaryResponseDto(summaries, page, slice.hasNext());
    }

    @Caching(evict = {
            @CacheEvict(value="invoiceSummaries", key="#firmId"),
            @CacheEvict(value="invoicePdfs", key = "#firmId + ':' + #id")}) //when we delete a summary, we delete both the summary and the associated stored file, so we evict both caches
    @Transactional
    public Summary deleteSummary(Long id, Long firmId){
        Summary summary = summaryRepository.findByIdAndFirmId(id, firmId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String filePath = summary.getPdfPath();
        summaryRepository.delete(summary);

        //This method is @Transactional, meaning that it runs in a transaction
        //The connection to the DB is opened until everything finishes, including the storage delete, to wait to commit everything or nothing
        //However, storage fails are not rolledback, so if we fail to delete the DB row, but we delete the file from storage, the storage deletion will not be rolledback
        //We will be left with a summary without a filepath
        //What we do is we force the storage deletion to run after the transaction is commited, and we just run the db row deletion inside the transaction
        if(filePath != null && !filePath.isBlank()){
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() { //Instead of this, we could have removed @Transactional and wrapped just the db row deletion inside a TransactionTemplate - same effect
                @Override
                public void afterCommit() { //runs after the commit
                    try {
                        storageClient.deleteFile(filePath);
                    }catch (Exception e){
                        //Log warning instead of throwing—DB row is already committed
                        log.warn("Failed to delete file from storage: {}", filePath, e);
                    }
                }
            });
        }
        return summary;
    }
}

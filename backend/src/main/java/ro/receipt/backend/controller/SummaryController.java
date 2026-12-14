package ro.receipt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.dtos.summary.PagedSummaryResponseDto;
import ro.receipt.backend.dtos.summary.SummaryResponseDto;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.service.SummaryService;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/summary")
public class SummaryController {

    private final SummaryService summaryService;

    public SummaryController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public PagedSummaryResponseDto getSummaries(@AuthenticationPrincipal Jwt jwt, @RequestParam(defaultValue = "0")int page, @RequestParam(defaultValue = "20") int size){
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page must be >= 0 and size must be between 1 and 100");
        }
        long firmId = Long.parseLong(jwt.getSubject());
        return summaryService.getSummaries(firmId, page, size);
    }

    @DeleteMapping("/delete/{id}")
    @ResponseStatus(HttpStatus.OK)
    public SummaryResponseDto deleteSummary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id){
        long firmId = Long.parseLong(jwt.getSubject());
        Summary deletedSummary = summaryService.deleteSummary(id, firmId);
        return SummaryResponseDto.from(deletedSummary);
    }
}

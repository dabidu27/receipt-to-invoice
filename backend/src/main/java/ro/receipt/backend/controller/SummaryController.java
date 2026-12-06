package ro.receipt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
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
    public List<SummaryResponseDto> getAllSummaries(@AuthenticationPrincipal Jwt jwt){
        long firmId = Long.parseLong(jwt.getSubject());
        return summaryService.getAllSummaries(firmId).stream().map(SummaryResponseDto::from).toList();
    }

    @DeleteMapping("/delete/{id}")
    @ResponseStatus(HttpStatus.OK)
    public SummaryResponseDto deleteSummary(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id){
        long firmId = Long.parseLong(jwt.getSubject());
        Summary deletedSummary = summaryService.deleteSummary(id, firmId);
        return SummaryResponseDto.from(deletedSummary);
    }
}

package ro.receipt.backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ro.receipt.backend.dtos.summary.SummaryResponseDto;
import ro.receipt.backend.entity.Summary;
import ro.receipt.backend.service.SummaryService;

import java.util.List;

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
}

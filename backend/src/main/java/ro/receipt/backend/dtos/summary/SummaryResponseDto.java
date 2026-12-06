package ro.receipt.backend.dtos.summary;

import ro.receipt.backend.entity.Summary;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

public record SummaryResponseDto(Long id,
                                 Integer number,
                                 Float total,
                                 String clientCui,
                                 Instant createdAt) {

    public static SummaryResponseDto from (Summary s){
        return new SummaryResponseDto(s.getId(), s.getNumber(), s.getTotal(), s.getClientCui(), s.getCreatedAt());
    }
}

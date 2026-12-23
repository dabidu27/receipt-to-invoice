package ro.receipt.backend.dtos.summary;

import ro.receipt.backend.entity.Summary;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;

public record SummaryResponseDto(Long id,
                                 Integer number,
                                 BigDecimal total,
                                 String clientName,
                                 Instant createdAt,
                                 String series,
                                 String issuedBy) {

    public static SummaryResponseDto from (Summary s){

        JsonNode clientNode = s.getClientData();
        String clientName = (clientNode != null && clientNode.hasNonNull("name")) ? clientNode.get("name").asText() : s.getClientCui(); //CUI as fallback
        return new SummaryResponseDto(s.getId(), s.getNumber(), s.getTotal(), clientName, s.getCreatedAt(), s.getSeries(), s.getIssuedBy());
    }
}

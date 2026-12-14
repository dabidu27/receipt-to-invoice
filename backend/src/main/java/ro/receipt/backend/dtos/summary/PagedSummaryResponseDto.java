package ro.receipt.backend.dtos.summary;

import java.util.List;

public record PagedSummaryResponseDto(List<SummaryResponseDto> items, int page, boolean hasNext) {
}

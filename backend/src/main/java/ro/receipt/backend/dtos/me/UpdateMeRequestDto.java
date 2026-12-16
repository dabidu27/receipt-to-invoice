package ro.receipt.backend.dtos.me;

import java.util.List;

public record UpdateMeRequestDto(String socialCapital, String invoiceSeries, List<String> ibans) {
}

package ro.receipt.backend.service;

import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.dtos.me.UpdateMeRequestDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.util.RomanianIbanResolver;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class FirmService {

    private final FirmRepository firmRepository;

    FirmService(FirmRepository firmRepository) { this.firmRepository = firmRepository; }

    public Firm getFirmById(Long id){
        return firmRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    //Springboot does not have an out of the box patch method for the repository
    //The workaround is to do a manual fetch of the row, update the object corresponding to the row (update the fields), and save the row again (update the row)
    //Everything in a transaction
    @Transactional
    public Firm patchFirm(Long id, UpdateMeRequestDto updateMeRequestDto){
        Firm firm =  firmRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        String rawSocialCapital = updateMeRequestDto.socialCapital();
        String socialCapital = (rawSocialCapital == null || rawSocialCapital.isBlank())
                ? null : rawSocialCapital.trim();
        String rawInvoiceSeries = updateMeRequestDto.invoiceSeries();
        String invoiceSeries = (rawInvoiceSeries == null || rawInvoiceSeries.isBlank())
                ? "INV" : rawInvoiceSeries.trim().toUpperCase();
        List<String> ibans = updateMeRequestDto.ibans();
        final Map<String, String> ibanBankAccount = new LinkedHashMap<>();
        if(ibans != null && !ibans.isEmpty()){
            for (String rawIban : ibans) {
                if (rawIban == null || rawIban.isBlank()) {
                    continue;
                }
                if (!RomanianIbanResolver.isValidIban(rawIban)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid IBAN: " + rawIban);
                }
                String formattedIban = RomanianIbanResolver.formatForDisplay(rawIban);
                String bankName = RomanianIbanResolver.resolveBankName(rawIban);
                ibanBankAccount.put(formattedIban, bankName);
            }
        }

        firm.setSocialCapital(socialCapital);
        firm.setInvoiceSeries(invoiceSeries);
        firm.setIbanBankAccount(ibanBankAccount);

        return firmRepository.save(firm);
    }
}

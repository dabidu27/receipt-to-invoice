package ro.receipt.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import ro.receipt.backend.client.AnafClient;
import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.dtos.anaf.AnafResponseDto;
import ro.receipt.backend.dtos.register.RegisterRequestDto;
import ro.receipt.backend.entity.Firm;
import ro.receipt.backend.exceptions.anaf.AnafNotFoundException;
import ro.receipt.backend.repository.FirmRepository;
import ro.receipt.backend.util.RomanianIbanResolver;
import ro.receipt.parser.CuiValidator;

import java.util.*;

@Service
public class RegisterService {

    private final AnafClient anafClient;
    private final FirmRepository firmRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate tx; //runs a block in 1 transaction
    private final JdbcTemplate jdbc; //to write raw sql queries for the table that counts the invoice number for each firm

    public RegisterService(AnafClient anafClient, FirmRepository firmRepository, PasswordEncoder passwordEncoder, TransactionTemplate tx, JdbcTemplate jdbc) {
        this.anafClient = anafClient;
        this.firmRepository = firmRepository;
        this.passwordEncoder = passwordEncoder;
        this.tx = tx;
        this.jdbc = jdbc;
    }

    public Firm register(RegisterRequestDto request){

        //Extract what is needed to make the request - email, password, cui, optionally iban and invoice series
        String email = request.email();
        String cui = request.cui().replaceAll("(?i)^\\s*RO", "").replaceAll("\\s", "");
        List<String> ibans = request.ibans();
        //Check if the CUI is valid
        if(!CuiValidator.isValid(cui))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid CUI");
        //Check if the firm is already registered
        if(firmRepository.existsByEmail(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        if(firmRepository.existsByCui(cui))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This firm already has an account");

        //Get firm info from anaf
        ClientInfoDto info = anafClient.getClientInfo(cui).orElseThrow(() -> new AnafNotFoundException(cui));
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

        String series = (request.invoiceSeries() == null || request.invoiceSeries().isBlank())
                ? "INV" : request.invoiceSeries().toUpperCase();
        Firm firm = new Firm(email, passwordEncoder.encode(request.password()), info.name(), info.cui(), info.regNumber(), info.address(), ibanBankAccount, series, info.county(), info.phone(), request.socialCapital());

        try{

            return tx.execute(status -> {
                Firm saved = firmRepository.save(firm);
                jdbc.update("insert into invoice_counters (firm_id) VALUES (?)", saved.getId());
                return saved;
            });

        }catch (DataIntegrityViolationException e){ //This will happen if 2 requests raced past the checks
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email or firm already registered");
        }

    }
}

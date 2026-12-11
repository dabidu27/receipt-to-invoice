package ro.receipt.backend.client;

import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import ro.receipt.backend.dtos.ClientInfoDto;
import ro.receipt.backend.dtos.anaf.AnafRequestDto;
import ro.receipt.backend.dtos.anaf.AnafResponseDto;
import ro.receipt.backend.exceptions.anaf.AnafNotFoundException;
import ro.receipt.backend.exceptions.anaf.AnafUnavailableException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

//The Anaf client will be used by the service that handles the invoice generation to get the client data
@Component
public class AnafClient {

    private static final String ANAF_URL = "https://webservicesp.anaf.ro/api/PlatitorTvaRest/v9/tva";
    private final RestClient restClient;

    public AnafClient(RestClient.Builder restClientBuilder){

        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).version(HttpClient.Version.HTTP_1_1).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(15));

        this.restClient = restClientBuilder.requestFactory(new BufferingClientHttpRequestFactory(factory)).build();
    }

    //Optional because the CUI may not exist in ANAF's database
    @Cacheable(
            value = "anafFirms",
            key = "#rawCui != null ? #rawCui.replaceAll('(?i)^\\s*RO|\\s+', '') : ''",
            unless = "#result == null"
    ) //cache the response
    public Optional<ClientInfoDto> getClientInfo(String rawCui){

        LoggerFactory.getLogger(AnafClient.class).info("Cache MISS for CUI {} — calling ANAF API", rawCui);

        String cui = rawCui == null ? "" : rawCui.replaceAll("(?i)^\\s*RO", "").replaceAll("\\s", "");
        if(!cui.matches("\\d{2,10}")){
            throw new IllegalArgumentException("Invalid CUI: " + rawCui);
        }

        //The body of the request to anaf must be a json array with 1 {cui, data} object, and cui is a number
        //this translates to a list with a map inside, or a List with an AnafRequestDto object inside
        List<AnafRequestDto> body = List.of(new AnafRequestDto(Long.parseLong(cui), LocalDate.now(ZoneId.of("Europe/Bucharest")).toString()));

        AnafResponseDto anafResponse = null;
        try{
            anafResponse = restClient.post().uri(ANAF_URL).contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(AnafResponseDto.class);
        }catch (HttpClientErrorException.NotFound e){
            //CUI not found
            throw new AnafNotFoundException(cui);
        }catch (RestClientException e){ //ANAF timeouts
            throw new AnafUnavailableException("ANAF request failed", e);
        }
        if(anafResponse == null || anafResponse.found() == null || anafResponse.found().isEmpty())
            return Optional.empty();
        var entry = anafResponse.found().getFirst(); //we always get the first entry (anaf may return the data for more clients at once)
        var general = entry.generalData(); //the data of the first entry
        if(general == null)
            return Optional.empty();

        boolean vatRegistered = entry.vatRegistration() != null && Boolean.TRUE.equals(entry.vatRegistration().vatRegistered());
        boolean isInactive = entry.inactiveStatus() != null && Boolean.TRUE.equals(entry.inactiveStatus().inactive());

        String rawCounty = entry.headquartersAddress() != null ? entry.headquartersAddress().county() : null;
        String county = (rawCounty == null || rawCounty.isBlank() || "-".equals(rawCounty.trim()))
                ? null
                : rawCounty.trim();

        String rawPhone = general.telefon();
        String phone = (rawPhone == null || rawPhone.isBlank() || "-".equals(rawPhone.trim()))
                ? null
                : rawPhone.trim();

        return Optional.of(new ClientInfoDto(String.valueOf(general.cui()),
                general.denumire(),
                general.adresa(),
                general.nrRegCom(),
                vatRegistered,
                !isInactive,
                Boolean.TRUE.equals(general.eInvoiceRegistered()),
                county,
                phone
        ));
    }
}

package ro.receipt.backend.dtos.anaf;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;


//Anaf response:
//{
//        "cod": 200,
//        "message": "SUCCESS",
//        "found": [
    //        {
        //        "date_generale": {
        //        "cui": 12345678,
        //        "data": "2026-11-30",
        //        "denumire": "EXEMPLU SRL",
        //        "adresa": "STR. EXEMPLU NR. 1",
        //        "nrRegCom": "J40/1234/2020",
        //        "telefon": "0700000000",
        //        "cod_CAEN": "6201",
        //        "stare_inregistrare": "INREGISTRAT"
        //        },
        //        "inregistrare_scop_Tva": {
        //        "scpTVA": true
        //        },
        //        "inregistrare_RTVAI": { ... }
    //        }
//        ],
//        "notFound": []
// }

//Ignore the fields that we do not need
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnafResponseDto(Integer cod, String message, List<FoundCompany> found) { //the parameters are the top level fields

    //Inside the "function", we have the nested records
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FoundCompany(@JsonProperty("date_generale") GeneralData generalData,
                               @JsonProperty("inregistrare_scop_Tva") VatRegistration vatRegistration,
                               @JsonProperty("stare_inactiv") InactiveStatus inactiveStatus,
                               @JsonProperty("adresa_sediu_social") HeadquartersAddress headquartersAddress){} //Override the JSON field name

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeneralData(Long cui, String denumire, String adresa, String nrRegCom, String telefon, @JsonProperty("statusRO_e_Factura") Boolean eInvoiceRegistered){}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record VatRegistration(@JsonProperty("scpTVA") Boolean vatRegistered){}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InactiveStatus(@JsonProperty("statusInactivi") Boolean inactive){}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HeadquartersAddress(@JsonProperty("sdenumire_Judet") String county,
                                      @JsonProperty("sdenumire_Localitate") String city){}
}

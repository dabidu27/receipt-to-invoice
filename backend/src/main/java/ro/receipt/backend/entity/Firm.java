package ro.receipt.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name="firms")
public class Firm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String email;
    private String passwordHash;
    private String name;
    private String cui;
    private String regNumber;
    private String address;
    private String invoiceSeries;
    private String county;
    private String phone;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "iban_bank_account", columnDefinition = "jsonb", nullable = true)
    private Map<String, String> ibanBankAccount;

    @Column(name="social_capital")
    private String socialCapital;

    //Auto-generated with now() by the db
    @Column(updatable = false, insertable = false)
    private Instant createdAt;

    public Firm(){}

    public Firm(String email, String passwordHash, String name, String cui, String regNumber, String address, Map<String, String> ibanBankAccount, String invoiceSeries, String county, String phone, String socialCapital) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.cui = cui;
        this.regNumber = regNumber;
        this.address = address;
        this.ibanBankAccount = ibanBankAccount;
        this.invoiceSeries = invoiceSeries;
        this.county = county;
        this.phone = phone;
        this.socialCapital = socialCapital;
    }

    public Long getId(){
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getName() {
        return name;
    }

    public String getCui() {
        return cui;
    }

    public String getRegNumber() {
        return regNumber;
    }

    public String getAddress() {
        return address;
    }

    public String getInvoiceSeries() {
        return invoiceSeries;
    }

    public String getCounty() {
        return county;
    }

    public String getPhone() {
        return phone;
    }

    public Map<String, String> getIbanBankAccount() {
        return ibanBankAccount;
    }

    public String getSocialCapital(){
        return socialCapital;
    }

    public void setSocialCapital(String socialCapital) {
        this.socialCapital = socialCapital;
    }

    public void setIbanBankAccount(Map<String, String> ibanBankAccount) {
        this.ibanBankAccount = ibanBankAccount;
    }

    public void setInvoiceSeries(String invoiceSeries) {
        this.invoiceSeries = invoiceSeries;
    }
}

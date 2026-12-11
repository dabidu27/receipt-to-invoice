package ro.receipt.backend.entity;

import jakarta.persistence.*;

import java.time.Instant;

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
    private String iban;
    private String invoiceSeries;
    private String county;
    private String phone;

    //Auto-generated with now() by the db
    @Column(updatable = false, insertable = false)
    private Instant createdAt;

    public Firm(){}

    public Firm(String email, String passwordHash, String name, String cui, String regNumber, String address, String iban, String invoiceSeries, String county, String phone) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.name = name;
        this.cui = cui;
        this.regNumber = regNumber;
        this.address = address;
        this.iban = iban;
        this.invoiceSeries = invoiceSeries;
        this.county = county;
        this.phone = phone;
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

    public String getIban() {
        return iban;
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
}

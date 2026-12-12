package ro.receipt.backend.entity;

import com.nimbusds.jose.shaded.gson.JsonObject;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class Summary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="firm_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Firm firm;

    private String series;
    private Integer number;
    private String status;
    private BigDecimal total;
    @Column(name = "idempotency_key", unique = true)
    private UUID idempotencyKey;
    private String clientCui;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode clientData;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode receiptData;
    private String issuedBy;
    private String pdfPath;
    @Column(updatable = false, insertable = false)
    private Instant createdAt;

    public Summary() {
    }

    public Summary(Long id, Firm firm, String series, Integer number, BigDecimal total, String status, UUID idempotencyKey, String clientCui, JsonNode clientData, JsonNode receiptData, String issuedBy, String pdfPath) {
        this.id = id;
        this.firm = firm;
        this.series = series;
        this.number = number;
        this.status = status;
        this.idempotencyKey = idempotencyKey;
        this.total = total;
        this.clientCui = clientCui;
        this.clientData = clientData;
        this.receiptData = receiptData;
        this.issuedBy = issuedBy;
        this.pdfPath = pdfPath;
    }

    public Summary(Firm firm, String series, Integer number, String status, BigDecimal total, UUID idempotencyKey, String clientCui, JsonNode clientData, JsonNode receiptData, String issuedBy, String pdfPath) {
        this.firm = firm;
        this.series = series;
        this.number = number;
        this.status = status;
        this.total = total;
        this.idempotencyKey = idempotencyKey;
        this.clientCui = clientCui;
        this.clientData = clientData;
        this.receiptData = receiptData;
        this.issuedBy = issuedBy;
        this.pdfPath = pdfPath;
    }

    public Long getId() {
        return id;
    }

    public Firm getFirm() {
        return firm;
    }

    public String getSeries() {
        return series;
    }

    public Integer getNumber() {
        return number;
    }

    public String getStatus() {
        return status;
    }

    public UUID getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getClientCui() {
        return clientCui;
    }

    public JsonNode getClientData() {
        return clientData;
    }

    public JsonNode getReceiptData() {
        return receiptData;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public String getPdfPath() {
        return pdfPath;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getTotal() {
        return total;
    }
}

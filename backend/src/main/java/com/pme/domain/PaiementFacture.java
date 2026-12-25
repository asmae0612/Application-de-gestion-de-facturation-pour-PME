package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaiementFacture {

    private Integer id;
    private Integer paiementId;
    private Integer factureId;
    private BigDecimal montantAlloue;
    private LocalDateTime createdAt;

    public PaiementFacture() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getPaiementId() { return paiementId; }
    public void setPaiementId(Integer paiementId) { this.paiementId = paiementId; }
    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }
    public BigDecimal getMontantAlloue() { return montantAlloue; }
    public void setMontantAlloue(BigDecimal montantAlloue) { this.montantAlloue = montantAlloue; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
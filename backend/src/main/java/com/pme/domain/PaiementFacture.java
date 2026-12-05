package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Table(name = "paiement_facture")
public class PaiementFacture {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "paiement_id")
    private Integer paiementId;

    @Column(name = "facture_id")
    private Integer factureId;

    @Column(name = "montant_alloue")
    private BigDecimal montantAlloue = BigDecimal.ZERO;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public PaiementFacture() {
    }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getFactureId() { return factureId; }
    public void setFactureId(Integer factureId) { this.factureId = factureId; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public BigDecimal getMontantAlloue() { return montantAlloue; }
    public void setMontantAlloue(BigDecimal montantAlloue) { this.montantAlloue = montantAlloue; }

    public Integer getPaiementId() { return paiementId; }
    public void setPaiementId(Integer paiementId) { this.paiementId = paiementId; }
}
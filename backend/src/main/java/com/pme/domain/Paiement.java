package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Table(name = "paiement")
public class Paiement {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "reference")
    private String reference;
    @Column(name = "client_id")
    private Integer clientId;
    @Column(name = "date_paiement")
    private LocalDate datePaiement;
    @Column(name = "mode_paiement")
    private String modePaiement;
    @Column(name = "montant")
    private BigDecimal montant;
    @Column(name = "notes")
    private String notes;
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // pas de @Column : renvoyés dans le JSON seulement
    private List<PaiementFacture> allocations = new ArrayList<>();
    private String factures; // ex. "FAC-2026-0001, FAC-2026-0002"

    public Paiement() {}

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public Integer getClientId() { return clientId; }
    public void setClientId(Integer clientId) { this.clientId = clientId; }
    public LocalDate getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDate datePaiement) { this.datePaiement = datePaiement; }
    public String getModePaiement() { return modePaiement; }
    public void setModePaiement(String modePaiement) { this.modePaiement = modePaiement; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<PaiementFacture> getAllocations() { return allocations; }
    public void setAllocations(List<PaiementFacture> allocations) { this.allocations = allocations; }
    public String getFactures() { return factures; }
    public void setFactures(String factures) { this.factures = factures; }
}
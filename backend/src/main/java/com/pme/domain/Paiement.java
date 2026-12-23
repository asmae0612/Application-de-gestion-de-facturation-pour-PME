package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Paiement {

    private Integer id;
    private String reference;
    private Integer clientId;
    private LocalDate datePaiement;
    private String modePaiement;
    private BigDecimal montant;
    private String notes;
    private LocalDateTime createdAt;
    private List<PaiementFacture> allocations = new ArrayList<>();
    private String factures;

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
package com.pme.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class DevisVersion {

    private Integer id;
    private Integer devisId;
    private Integer numeroVersion;
    private String contenu;
    private BigDecimal totalTtc = BigDecimal.ZERO;
    private String motif;
    private LocalDateTime createdAt;

    public DevisVersion() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getDevisId() { return devisId; }
    public void setDevisId(Integer devisId) { this.devisId = devisId; }
    public Integer getNumeroVersion() { return numeroVersion; }
    public void setNumeroVersion(Integer numeroVersion) { this.numeroVersion = numeroVersion; }
    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }
    public BigDecimal getTotalTtc() { return totalTtc; }
    public void setTotalTtc(BigDecimal totalTtc) { this.totalTtc = totalTtc; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
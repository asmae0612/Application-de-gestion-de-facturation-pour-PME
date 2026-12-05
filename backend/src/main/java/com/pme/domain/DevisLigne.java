package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.math.BigDecimal;

@Table(name = "devis_ligne")
public class DevisLigne {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "devis_id")
    private Integer devisId;

    @Column(name = "produit_id")
    private Integer produitId;

    @Column(name = "service_id")
    private Integer serviceId;

    @Column(name = "designation")
    private String designation;

    @Column(name = "quantite")
    private Integer quantite = 1;

    @Column(name = "prix_unitaire")
    private BigDecimal prixUnitaire = BigDecimal.ZERO;

    @Column(name = "remise")
    private BigDecimal remise = BigDecimal.ZERO;

    @Column(name = "taux_tva")
    private BigDecimal tauxTva = new BigDecimal("20");

    @Column(name = "total_ht")
    private BigDecimal totalHt = BigDecimal.ZERO;

    public DevisLigne() {
    }

    public String getDesignation() { return designation; }
    public void setDesignation(String designation) { this.designation = designation; }

    public Integer getDevisId() { return devisId; }
    public void setDevisId(Integer devisId) { this.devisId = devisId; }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public BigDecimal getPrixUnitaire() { return prixUnitaire; }
    public void setPrixUnitaire(BigDecimal prixUnitaire) { this.prixUnitaire = prixUnitaire; }

    public Integer getProduitId() { return produitId; }
    public void setProduitId(Integer produitId) { this.produitId = produitId; }

    public Integer getQuantite() { return quantite; }
    public void setQuantite(Integer quantite) { this.quantite = quantite; }

    public BigDecimal getRemise() { return remise; }
    public void setRemise(BigDecimal remise) { this.remise = remise; }

    public Integer getServiceId() { return serviceId; }
    public void setServiceId(Integer serviceId) { this.serviceId = serviceId; }

    public BigDecimal getTauxTva() { return tauxTva; }
    public void setTauxTva(BigDecimal tauxTva) { this.tauxTva = tauxTva; }

    public BigDecimal getTotalHt() { return totalHt; }
    public void setTotalHt(BigDecimal totalHt) { this.totalHt = totalHt; }
}
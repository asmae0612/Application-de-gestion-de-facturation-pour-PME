package com.pme.domain;

public class BonLivraisonLigne {

    private Integer id;
    private Integer bonLivraisonId;
    private Integer commandeLigneId;
    private Integer quantiteLivree;

    public BonLivraisonLigne() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getBonLivraisonId() { return bonLivraisonId; }
    public void setBonLivraisonId(Integer bonLivraisonId) { this.bonLivraisonId = bonLivraisonId; }
    public Integer getCommandeLigneId() { return commandeLigneId; }
    public void setCommandeLigneId(Integer commandeLigneId) { this.commandeLigneId = commandeLigneId; }
    public Integer getQuantiteLivree() { return quantiteLivree; }
    public void setQuantiteLivree(Integer quantiteLivree) { this.quantiteLivree = quantiteLivree; }
}
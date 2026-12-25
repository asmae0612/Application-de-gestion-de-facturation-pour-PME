package com.pme.domain;

import java.time.LocalDateTime;

public class LitigeHistorique {

    private Integer id;
    private Integer litigeId;
    private LocalDateTime dateAction;
    private Integer auteurId;
    private String ancienStatut;
    private String nouveauStatut;
    private String decision;
    private String commentaire;

    public LitigeHistorique() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getLitigeId() { return litigeId; }
    public void setLitigeId(Integer litigeId) { this.litigeId = litigeId; }
    public LocalDateTime getDateAction() { return dateAction; }
    public void setDateAction(LocalDateTime dateAction) { this.dateAction = dateAction; }
    public Integer getAuteurId() { return auteurId; }
    public void setAuteurId(Integer auteurId) { this.auteurId = auteurId; }
    public String getAncienStatut() { return ancienStatut; }
    public void setAncienStatut(String ancienStatut) { this.ancienStatut = ancienStatut; }
    public String getNouveauStatut() { return nouveauStatut; }
    public void setNouveauStatut(String nouveauStatut) { this.nouveauStatut = nouveauStatut; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
}
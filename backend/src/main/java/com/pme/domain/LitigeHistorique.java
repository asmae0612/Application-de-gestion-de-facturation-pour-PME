package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.time.LocalDateTime;

@Table(name = "litige_historique")
public class LitigeHistorique {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "litige_id")
    private Integer litigeId;
    @Column(name = "date_action")
    private LocalDateTime dateAction;
    @Column(name = "auteur_id")
    private Integer auteurId;
    @Column(name = "ancien_statut")
    private String ancienStatut;
    @Column(name = "nouveau_statut")
    private String nouveauStatut;
    @Column(name = "decision")
    private String decision;
    @Column(name = "commentaire")
    private String commentaire;

    public LitigeHistorique() {}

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
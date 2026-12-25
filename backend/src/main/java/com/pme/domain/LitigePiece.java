package com.pme.domain;

import java.time.LocalDateTime;

public class LitigePiece {

    private Integer id;
    private Integer litigeId;
    private String nomFichier;
    private String chemin;
    private LocalDateTime dateAjout;

    public LitigePiece() {
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getLitigeId() { return litigeId; }
    public void setLitigeId(Integer litigeId) { this.litigeId = litigeId; }
    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }
    public String getChemin() { return chemin; }
    public void setChemin(String chemin) { this.chemin = chemin; }
    public LocalDateTime getDateAjout() { return dateAjout; }
    public void setDateAjout(LocalDateTime dateAjout) { this.dateAjout = dateAjout; }
}
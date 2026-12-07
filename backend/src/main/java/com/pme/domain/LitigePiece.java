package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;

import java.time.LocalDateTime;

@Table(name = "litige_piece")
public class LitigePiece {

    @Id
    @Column(name = "id")
    private Integer id;
    @Column(name = "litige_id")
    private Integer litigeId;
    @Column(name = "nom_fichier")
    private String nomFichier;
    @Column(name = "chemin")
    private String chemin;
    @Column(name = "date_ajout")
    private LocalDateTime dateAjout;

    public LitigePiece() {}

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
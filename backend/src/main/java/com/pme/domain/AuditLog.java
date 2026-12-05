package com.pme.domain;

import com.pme.orm.Column;
import com.pme.orm.Id;
import com.pme.orm.Table;
import java.time.LocalDateTime;

@Table(name = "audit_log")
public class AuditLog {

    @Id
    @Column(name = "id")
    private Integer id;

    @Column(name = "utilisateur_id")
    private Integer utilisateurId;

    @Column(name = "action")
    private String action;

    @Column(name = "entite")
    private String entite;

    @Column(name = "entite_id")
    private String entiteId;

    @Column(name = "details")
    private String details;

    @Column(name = "adresse_ip")
    private String adresseIp;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public AuditLog() {
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getAdresseIp() {
        return adresseIp;
    }

    public void setAdresseIp(String adresseIp) {
        this.adresseIp = adresseIp;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public String getEntite() {
        return entite;
    }

    public void setEntite(String entite) {
        this.entite = entite;
    }

    public String getEntiteId() {
        return entiteId;
    }

    public void setEntiteId(String entiteId) {
        this.entiteId = entiteId;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Integer utilisateurId) {
        this.utilisateurId = utilisateurId;
    }
}
package com.pme.service;

import com.pme.domain.Utilisateur;
import com.pme.exception.AppException;
import com.pme.repository.UtilisateurRepository;
import com.pme.security.JwtUtil;
import org.mindrot.jbcrypt.BCrypt;

public class AuthService {

    private final UtilisateurRepository repo;
    private final JwtUtil jwt;

    public AuthService(UtilisateurRepository repo, JwtUtil jwt) {
        this.repo = repo;
        this.jwt = jwt;
    }

    // Vérifie le mot de passe et renvoie un token
    public String login(String login, String password) {
        if (login == null || password == null)
            throw new AppException(400, "Identifiant et mot de passe obligatoires");

        Utilisateur u = repo.findByLogin(login.trim())
                .orElseThrow(() -> new AppException(401, "Identifiants invalides"));

        System.out.println("Login: " + u.getUsername() + " | Hash lu: [" + u.getPasswordHash() + "]");

        if (!BCrypt.checkpw(password, u.getPasswordHash()))
            throw new AppException(401, "Identifiants invalides");
        if (!Boolean.TRUE.equals(u.getActif()))
            throw new AppException(401, "Compte desactive");

        return jwt.generate(u);
    }

    public Utilisateur findById(int id) {
        return repo.findById(id).orElseThrow(() -> new AppException(404, "Utilisateur introuvable"));
    }

    // Crée admin / admin123 si la table est vide
    public void creerAdminSiVide() {
        if (!repo.findAll().isEmpty()) return;
        Utilisateur admin = new Utilisateur();
        admin.setUsername("admin");
        admin.setEmail("admin@pme.local");
        admin.setPasswordHash(BCrypt.hashpw("admin123", BCrypt.gensalt(10)));
        admin.setNom("Administrateur");
        admin.setRole("ADMIN");
        repo.save(admin);
        System.out.println("Compte admin cree : admin / admin123");
    }
}
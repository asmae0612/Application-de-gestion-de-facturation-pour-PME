package com.pme.service;

import com.pme.domain.Utilisateur;
import com.pme.exception.AppException;
import com.pme.repository.UtilisateurRepository;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class UtilisateurService {

    private static final Set<String> ROLES = Set.of(
            "ADMIN", "RESPONSABLE_COMMERCIAL", "AGENT_FACTURATION", "GESTIONNAIRE_FINANCIER");

    private final UtilisateurRepository repo;
    private final AuditService audit;

    public UtilisateurService(UtilisateurRepository repo, AuditService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    public List<Utilisateur> findAll() {
        return repo.findAll();
    }

    public Utilisateur findById(int id) {
        return repo.findById(id).orElseThrow(() -> new AppException(404, "Utilisateur introuvable : " + id));
    }

    public Utilisateur create(Map<String, Object> body, Integer userId) {
        String username = texte(body, "username");
        String email = texte(body, "email");
        String password = texte(body, "password");
        String role = texte(body, "role");

        if (username == null) throw new AppException(400, "username obligatoire");
        if (email == null || !email.contains("@")) throw new AppException(400, "E-mail invalide");
        verifierMotDePasse(password);
        verifierRole(role);
        if (repo.findByLogin(username).isPresent()) throw new AppException(409, "Ce nom d'utilisateur existe déjà");
        if (repo.findByLogin(email).isPresent()) throw new AppException(409, "Cet e-mail existe déjà");

        Utilisateur u = new Utilisateur();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt(10)));
        u.setNom(texte(body, "nom"));
        u.setRole(role);
        u.setActif(true);
        repo.save(u);

        audit.log(userId, "CREATE", "UTILISATEUR", u.getId(), "Creation compte " + username + " (" + role + ")");
        return u;
    }

    public Utilisateur update(int id, Map<String, Object> body, Integer userId) {
        Utilisateur u = findById(id);

        String email = texte(body, "email");
        if (email != null) {
            if (!email.contains("@")) throw new AppException(400, "E-mail invalide");
            repo.findByLogin(email).ifPresent(autre -> {
                if (!autre.getId().equals(id)) throw new AppException(409, "Cet e-mail existe déjà");
            });
            u.setEmail(email);
        }
        if (texte(body, "nom") != null) u.setNom(texte(body, "nom"));

        String role = texte(body, "role");
        if (role != null) {
            verifierRole(role);
            if (id == userId && !role.equals(u.getRole()))
                throw new AppException(400, "Vous ne pouvez pas changer votre propre rôle");
            u.setRole(role);
        }
        String password = texte(body, "password");
        if (password != null) {
            verifierMotDePasse(password);
            u.setPasswordHash(BCrypt.hashpw(password, BCrypt.gensalt(10)));
        } else {
            u.setPasswordHash(null);
        }
        repo.save(u);

        audit.log(userId, "UPDATE", "UTILISATEUR", id, "Modification compte " + u.getUsername());
        return u;
    }

    public Utilisateur changerActif(int id, boolean actif, Integer userId) {
        if (id == userId && !actif)
            throw new AppException(400, "Vous ne pouvez pas désactiver votre propre compte");
        Utilisateur u = findById(id);
        u.setPasswordHash(null);
        u.setActif(actif);
        repo.save(u);

        audit.log(userId, actif ? "ACTIVER" : "DESACTIVER", "UTILISATEUR", id, u.getUsername());
        return u;
    }

    private String texte(Map<String, Object> body, String cle) {
        Object v = body.get(cle);
        if (v == null || v.toString().isBlank()) return null;
        return v.toString().trim();
    }

    private void verifierRole(String role) {
        if (role == null || !ROLES.contains(role))
            throw new AppException(400, "Rôle invalide : " + ROLES);
    }

    private void verifierMotDePasse(String p) {
        if (p == null || p.length() < 6)
            throw new AppException(400, "Le mot de passe doit contenir au moins 6 caractères");
    }
}
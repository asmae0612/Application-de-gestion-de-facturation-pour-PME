package com.pme.repository;

import com.pme.domain.Facture;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class FactureRepository extends GenericRepository<Facture, Integer> {

    public FactureRepository(DataSource dataSource) {
        super(Facture.class, dataSource);
    }

    public List<Facture> findByStatut(String statut) {
        return findAll().stream()
                .filter(f -> statut.equalsIgnoreCase(f.getStatut()))
                .sorted(Comparator.comparing(Facture::getId).reversed())
                .toList();
    }

    // Facture non annulée d'une commande (une commande = une seule facture active)
    public Optional<Facture> findActiveByCommande(int commandeId) {
        return findAll().stream()
                .filter(f -> f.getCommandeId() != null && f.getCommandeId() == commandeId)
                .filter(f -> !"ANNULEE".equals(f.getStatut()))
                .findFirst();
    }

    // Créances : factures validées pas encore totalement payées
    public List<Facture> findCreances() {
        return findAll().stream()
                .filter(f -> List.of("VALIDEE", "PARTIELLEMENT_PAYEE", "EN_RETARD").contains(f.getStatut()))
                .sorted(Comparator.comparing(Facture::getDateEcheance,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }
}
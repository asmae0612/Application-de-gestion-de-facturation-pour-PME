package com.pme.repository;

import com.pme.domain.Litige;
import com.pme.orm.GenericRepository;

import javax.sql.DataSource;
import java.util.Comparator;
import java.util.List;

public class LitigeRepository extends GenericRepository<Litige, Integer> {

    public LitigeRepository(DataSource dataSource) {
        super(Litige.class, dataSource);
    }

    public List<Litige> findByStatut(String statut) {
        return findAll().stream()
                .filter(l -> statut.equalsIgnoreCase(l.getStatut()))
                .sorted(Comparator.comparing(Litige::getId).reversed())
                .toList();
    }

    public List<Litige> findByClient(int clientId) {
        return findAll().stream()
                .filter(l -> l.getClientId() != null && l.getClientId() == clientId)
                .sorted(Comparator.comparing(Litige::getId).reversed())
                .toList();
    }

    // Y a-t-il déjà un litige pas encore résolu / clos pour cette facture ?
    public boolean existeOuvertPourFacture(int factureId) {
        return findAll().stream().anyMatch(l ->
                l.getFactureId() != null && l.getFactureId() == factureId
                        && !"RESOLU".equals(l.getStatut()) && !"CLOS".equals(l.getStatut()));
    }

    // Client bloqué : un litige avec la décision CLIENT_BLOQUE qui n'est pas encore CLOS
    public boolean clientBloque(int clientId) {
        return findAll().stream().anyMatch(l ->
                l.getClientId() != null && l.getClientId() == clientId
                        && "CLIENT_BLOQUE".equals(l.getDecision())
                        && !"CLOS".equals(l.getStatut()));
    }
}
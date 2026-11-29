package com.pme.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class CalculDocument {

    private static final BigDecimal CENT = new BigDecimal("100");

    private CalculDocument() {
    }

    public record LigneCalcul(int quantite, BigDecimal prixUnitaire,
                              BigDecimal remisePourcent, BigDecimal tauxTva) {
    }

    public record Resultat(BigDecimal totalHt, BigDecimal totalTva,
                           BigDecimal totalTtc, Map<BigDecimal, BigDecimal> tvaParTaux) {
    }

    /** HT d'une ligne = quantité x prix x (1 - remise %), arrondi à 2 décimales. */
    public static BigDecimal totalHtLigne(LigneCalcul l) {
        BigDecimal brut = l.prixUnitaire().multiply(BigDecimal.valueOf(l.quantite()));
        BigDecimal facteur = CENT.subtract(l.remisePourcent());
        return brut.multiply(facteur).divide(CENT, 2, RoundingMode.HALF_UP);
    }

    /** Totaux d'un document : HT, TVA par taux, TTC. */
    public static Resultat calculer(List<LigneCalcul> lignes) {
        BigDecimal totalHt = BigDecimal.ZERO.setScale(2);
        Map<BigDecimal, BigDecimal> htParTaux = new TreeMap<>();

        for (LigneCalcul l : lignes) {
            BigDecimal ht = totalHtLigne(l);
            totalHt = totalHt.add(ht);
            htParTaux.merge(l.tauxTva(), ht, BigDecimal::add);
        }

        BigDecimal totalTva = BigDecimal.ZERO.setScale(2);
        Map<BigDecimal, BigDecimal> tvaParTaux = new TreeMap<>();
        for (Map.Entry<BigDecimal, BigDecimal> e : htParTaux.entrySet()) {
            BigDecimal tva = e.getValue().multiply(e.getKey())
                    .divide(CENT, 2, RoundingMode.HALF_UP);
            tvaParTaux.put(e.getKey(), tva);
            totalTva = totalTva.add(tva);
        }

        return new Resultat(totalHt, totalTva, totalHt.add(totalTva), tvaParTaux);
    }
}
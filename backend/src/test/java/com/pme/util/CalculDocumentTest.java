package com.pme.util;

import com.pme.util.CalculDocument.LigneCalcul;
import com.pme.util.CalculDocument.Resultat;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculDocumentTest {

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void ligneSansRemise() {
        Resultat r = CalculDocument.calculer(List.of(
                new LigneCalcul(10, bd("120.00"), bd("0"), bd("20"))));
        assertEquals(bd("1200.00"), r.totalHt());
        assertEquals(bd("240.00"), r.totalTva());
        assertEquals(bd("1440.00"), r.totalTtc());
    }

    @Test
    void ligneAvecRemise() {
        Resultat r = CalculDocument.calculer(List.of(
                new LigneCalcul(2, bd("100.00"), bd("10"), bd("20"))));
        assertEquals(bd("180.00"), r.totalHt());
        assertEquals(bd("36.00"), r.totalTva());
        assertEquals(bd("216.00"), r.totalTtc());
    }

    @Test
    void plusieursTauxDeTva() {
        Resultat r = CalculDocument.calculer(List.of(
                new LigneCalcul(1, bd("100.00"), bd("0"), bd("20")),
                new LigneCalcul(1, bd("200.00"), bd("0"), bd("10"))));
        assertEquals(bd("300.00"), r.totalHt());
        assertEquals(bd("40.00"), r.totalTva());
        assertEquals(bd("340.00"), r.totalTtc());
        assertEquals(2, r.tvaParTaux().size());
    }

    @Test
    void arrondiADeuxDecimales() {
        BigDecimal ht = CalculDocument.totalHtLigne(
                new LigneCalcul(3, bd("10.005"), bd("0"), bd("20")));
        assertEquals(bd("30.02"), ht);
    }
}
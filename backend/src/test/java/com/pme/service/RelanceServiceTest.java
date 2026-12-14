package com.pme.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelanceServiceTest {

    @Test
    void pasDeRetardPasDeRelance() {
        assertEquals(0, RelanceService.niveauPourRetard(0));
        assertEquals(0, RelanceService.niveauPourRetard(-5));
    }

    @Test
    void niveau1PendantLesDeuxPremieresSemaines() {
        assertEquals(1, RelanceService.niveauPourRetard(1));
        assertEquals(1, RelanceService.niveauPourRetard(14));
    }

    @Test
    void niveau2DeQuinzeAVingtNeufJours() {
        assertEquals(2, RelanceService.niveauPourRetard(15));
        assertEquals(2, RelanceService.niveauPourRetard(29));
    }

    @Test
    void niveau3AuDelaDeTrenteJours() {
        assertEquals(3, RelanceService.niveauPourRetard(30));
        assertEquals(3, RelanceService.niveauPourRetard(365));
    }
}

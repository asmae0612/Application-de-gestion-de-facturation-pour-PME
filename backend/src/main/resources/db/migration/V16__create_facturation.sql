CREATE TABLE IF NOT EXISTS facture (
                                       id SERIAL PRIMARY KEY,
                                       numero VARCHAR(30) NOT NULL UNIQUE,
    client_id INTEGER NOT NULL REFERENCES client(id),
    commande_id INTEGER REFERENCES commande(id),
    date_emission DATE NOT NULL,
    date_echeance DATE,
    statut VARCHAR(25) NOT NULL DEFAULT 'BROUILLON',
    total_ht NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    total_tva NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    total_ttc NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    montant_paye NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_facture_client_id ON facture(client_id);
CREATE INDEX IF NOT EXISTS idx_facture_commande_id ON facture(commande_id);
CREATE INDEX IF NOT EXISTS idx_facture_statut ON facture(statut);

CREATE TABLE IF NOT EXISTS facture_ligne (
                                             id SERIAL PRIMARY KEY,
                                             facture_id INTEGER NOT NULL REFERENCES facture(id) ON DELETE CASCADE,
    produit_id INTEGER REFERENCES produit(id),
    service_id INTEGER REFERENCES service(id),
    designation VARCHAR(255) NOT NULL,
    quantite INTEGER NOT NULL,
    prix_unitaire NUMERIC(12, 2) NOT NULL,
    remise NUMERIC(5, 2),
    taux_tva NUMERIC(5, 2),
    total_ht NUMERIC(12, 2),
    CONSTRAINT chk_facture_ligne_cible CHECK (
(produit_id IS NOT NULL AND service_id IS NULL)
    OR (produit_id IS NULL AND service_id IS NOT NULL)
    OR (produit_id IS NULL AND service_id IS NULL)
    )
    );

CREATE INDEX IF NOT EXISTS idx_facture_ligne_facture_id ON facture_ligne(facture_id);
CREATE INDEX IF NOT EXISTS idx_facture_ligne_produit_id ON facture_ligne(produit_id);
CREATE INDEX IF NOT EXISTS idx_facture_ligne_service_id ON facture_ligne(service_id);
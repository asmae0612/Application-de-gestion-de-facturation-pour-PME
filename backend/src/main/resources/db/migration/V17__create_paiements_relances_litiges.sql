CREATE TABLE IF NOT EXISTS paiement (
                                        id SERIAL PRIMARY KEY,
                                        reference VARCHAR(50) NOT NULL UNIQUE,
    client_id INTEGER NOT NULL REFERENCES client(id),
    date_paiement DATE NOT NULL,
    mode_paiement VARCHAR(30) NOT NULL,
    montant NUMERIC(12, 2) NOT NULL,
    notes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_paiement_client_id ON paiement(client_id);
CREATE INDEX IF NOT EXISTS idx_paiement_date ON paiement(date_paiement);

CREATE TABLE IF NOT EXISTS paiement_facture (
                                                id SERIAL PRIMARY KEY,
                                                paiement_id INTEGER NOT NULL REFERENCES paiement(id) ON DELETE CASCADE,
    facture_id INTEGER NOT NULL REFERENCES facture(id) ON DELETE CASCADE,
    montant_alloue NUMERIC(12, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_paiement_facture UNIQUE (paiement_id, facture_id)
    );

CREATE INDEX IF NOT EXISTS idx_paiement_facture_paiement_id ON paiement_facture(paiement_id);
CREATE INDEX IF NOT EXISTS idx_paiement_facture_facture_id ON paiement_facture(facture_id);

CREATE TABLE IF NOT EXISTS relance (
                                       id SERIAL PRIMARY KEY,
                                       facture_id INTEGER NOT NULL REFERENCES facture(id) ON DELETE CASCADE,
    niveau INTEGER NOT NULL DEFAULT 1,
    date_relance DATE NOT NULL,
    canal VARCHAR(20),
    statut VARCHAR(20) NOT NULL DEFAULT 'ENVOYEE',
    commentaire TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_relance_facture_id ON relance(facture_id);

CREATE TABLE IF NOT EXISTS litige (
                                      id SERIAL PRIMARY KEY,
                                      facture_id INTEGER NOT NULL REFERENCES facture(id) ON DELETE CASCADE,
    client_id INTEGER NOT NULL REFERENCES client(id),
    motif VARCHAR(255) NOT NULL,
    description TEXT,
    statut VARCHAR(20) NOT NULL DEFAULT 'OUVERT',
    montant_conteste NUMERIC(12, 2),
    date_ouverture DATE NOT NULL,
    date_resolution DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_litige_facture_id ON litige(facture_id);
CREATE INDEX IF NOT EXISTS idx_litige_client_id ON litige(client_id);
CREATE INDEX IF NOT EXISTS idx_litige_statut ON litige(statut);
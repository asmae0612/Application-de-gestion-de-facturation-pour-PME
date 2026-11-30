CREATE TABLE IF NOT EXISTS fournisseur (
                                           id SERIAL PRIMARY KEY,
                                           code VARCHAR(50) NOT NULL UNIQUE,
    nom VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    telephone VARCHAR(30),
    adresse VARCHAR(255),
    ice VARCHAR(20),
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_fournisseur_nom ON fournisseur(nom);

CREATE TABLE IF NOT EXISTS depense (
                                       id SERIAL PRIMARY KEY,
                                       numero VARCHAR(30) NOT NULL UNIQUE,
    fournisseur_id INTEGER REFERENCES fournisseur(id),
    categorie VARCHAR(100),
    date_depense DATE NOT NULL,
    montant_ht NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    montant_tva NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    montant_ttc NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    statut VARCHAR(20) NOT NULL DEFAULT 'EN_ATTENTE',
    description TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_depense_fournisseur_id ON depense(fournisseur_id);
CREATE INDEX IF NOT EXISTS idx_depense_date ON depense(date_depense);
CREATE INDEX IF NOT EXISTS idx_depense_statut ON depense(statut);
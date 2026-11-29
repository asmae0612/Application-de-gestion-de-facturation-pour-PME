CREATE TABLE categorie (
                           id          SERIAL PRIMARY KEY,
                           nom         VARCHAR(100) NOT NULL UNIQUE,
                           description VARCHAR(255),
                           type        VARCHAR(20)  NOT NULL CHECK (type IN ('PRODUIT', 'SERVICE')),
                           actif       BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE produit (
                         id             SERIAL PRIMARY KEY,
                         code           VARCHAR(30)   NOT NULL UNIQUE,
                         nom            VARCHAR(150)  NOT NULL,
                         description    TEXT,
                         categorie_id   INTEGER       REFERENCES categorie(id),
                         prix_vente     NUMERIC(12,2) NOT NULL CHECK (prix_vente >= 0),
                         taux_tva       NUMERIC(5,2)  NOT NULL DEFAULT 20 CHECK (taux_tva BETWEEN 0 AND 100),
                         gere_en_stock  BOOLEAN       NOT NULL DEFAULT TRUE,
                         quantite_stock INTEGER       NOT NULL DEFAULT 0 CHECK (quantite_stock >= 0),
                         seuil_alerte   INTEGER       NOT NULL DEFAULT 0 CHECK (seuil_alerte >= 0),
                         actif          BOOLEAN       NOT NULL DEFAULT TRUE,
                         created_at     TIMESTAMP     NOT NULL DEFAULT now(),
                         updated_at     TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE service (
                         id                   SERIAL PRIMARY KEY,
                         code                 VARCHAR(30)   NOT NULL UNIQUE,
                         designation          VARCHAR(150)  NOT NULL,
                         description          TEXT,
                         categorie_id         INTEGER       REFERENCES categorie(id),
                         tarif                NUMERIC(12,2) NOT NULL CHECK (tarif >= 0),
                         modalite_facturation VARCHAR(20)   NOT NULL CHECK (modalite_facturation IN ('FORFAIT', 'HEURE', 'JOUR')),
                         taux_tva             NUMERIC(5,2)  NOT NULL DEFAULT 20 CHECK (taux_tva BETWEEN 0 AND 100),
                         actif                BOOLEAN       NOT NULL DEFAULT TRUE,
                         created_at           TIMESTAMP     NOT NULL DEFAULT now(),
                         updated_at           TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE grille_tarifaire (
                                  id          SERIAL PRIMARY KEY,
                                  nom         VARCHAR(100) NOT NULL UNIQUE,
                                  description VARCHAR(255),
                                  date_debut  DATE,
                                  date_fin    DATE,
                                  actif       BOOLEAN      NOT NULL DEFAULT TRUE,
                                  CHECK (date_fin IS NULL OR date_debut IS NULL OR date_fin >= date_debut)
);

CREATE TABLE ligne_grille_tarifaire (
                                        id         SERIAL PRIMARY KEY,
                                        grille_id  INTEGER       NOT NULL REFERENCES grille_tarifaire(id) ON DELETE CASCADE,
                                        produit_id INTEGER       REFERENCES produit(id),
                                        service_id INTEGER       REFERENCES service(id),
                                        prix       NUMERIC(12,2) NOT NULL CHECK (prix >= 0),
                                        CHECK ((produit_id IS NULL) <> (service_id IS NULL))
);

CREATE UNIQUE INDEX uq_grille_produit ON ligne_grille_tarifaire(grille_id, produit_id) WHERE produit_id IS NOT NULL;
CREATE UNIQUE INDEX uq_grille_service ON ligne_grille_tarifaire(grille_id, service_id) WHERE service_id IS NOT NULL;

ALTER TABLE client ADD COLUMN IF NOT EXISTS grille_tarifaire_id INTEGER REFERENCES grille_tarifaire(id);

CREATE INDEX idx_produit_categorie ON produit(categorie_id);
CREATE INDEX idx_service_categorie ON service(categorie_id);
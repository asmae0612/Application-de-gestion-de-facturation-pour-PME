CREATE SEQUENCE seq_devis START 1;

CREATE TABLE devis (
                       id                SERIAL PRIMARY KEY,
                       numero            VARCHAR(30)   NOT NULL UNIQUE,
                       client_id         INTEGER       NOT NULL REFERENCES client(id),
                       date_etablissement DATE         NOT NULL DEFAULT CURRENT_DATE,
                       date_validite     DATE          NOT NULL,
                       etat              VARCHAR(20)   NOT NULL DEFAULT 'EN_PREPARATION'
                           CHECK (etat IN ('EN_PREPARATION', 'ENVOYE', 'ACCEPTE', 'REFUSE', 'EXPIRE')),
                       version_courante  INTEGER       NOT NULL DEFAULT 1,
                       total_ht          NUMERIC(12,2) NOT NULL DEFAULT 0,
                       total_tva         NUMERIC(12,2) NOT NULL DEFAULT 0,
                       total_ttc         NUMERIC(12,2) NOT NULL DEFAULT 0,
                       notes             TEXT,
                       created_at        TIMESTAMP     NOT NULL DEFAULT now(),
                       updated_at        TIMESTAMP     NOT NULL DEFAULT now(),
                       CHECK (date_validite >= date_etablissement)
);

CREATE TABLE devis_ligne (
                             id            SERIAL PRIMARY KEY,
                             devis_id      INTEGER       NOT NULL REFERENCES devis(id) ON DELETE CASCADE,
                             produit_id    INTEGER       REFERENCES produit(id),
                             service_id    INTEGER       REFERENCES service(id),
                             designation   VARCHAR(255)  NOT NULL,
                             quantite      INTEGER       NOT NULL CHECK (quantite > 0),
                             prix_unitaire NUMERIC(12,2) NOT NULL CHECK (prix_unitaire >= 0),
                             remise        NUMERIC(5,2)  NOT NULL DEFAULT 0 CHECK (remise BETWEEN 0 AND 100),
                             taux_tva      NUMERIC(5,2)  NOT NULL CHECK (taux_tva BETWEEN 0 AND 100),
                             total_ht      NUMERIC(12,2) NOT NULL,
                             CHECK ((produit_id IS NULL) <> (service_id IS NULL))
);

CREATE TABLE devis_version (
                               id             SERIAL PRIMARY KEY,
                               devis_id       INTEGER       NOT NULL REFERENCES devis(id) ON DELETE CASCADE,
                               numero_version INTEGER       NOT NULL,
                               contenu        JSONB         NOT NULL,
                               total_ttc      NUMERIC(12,2) NOT NULL,
                               motif          VARCHAR(255),
                               created_at     TIMESTAMP     NOT NULL DEFAULT now(),
                               UNIQUE (devis_id, numero_version)
);

CREATE INDEX idx_devis_client ON devis(client_id);
CREATE INDEX idx_devis_etat ON devis(etat);
CREATE INDEX idx_devis_ligne_devis ON devis_ligne(devis_id);
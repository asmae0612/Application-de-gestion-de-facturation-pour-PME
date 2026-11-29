CREATE SEQUENCE seq_commande START 1;

CREATE TABLE commande (
                          id                    SERIAL PRIMARY KEY,
                          numero                VARCHAR(30)   NOT NULL UNIQUE,
                          client_id             INTEGER       NOT NULL REFERENCES client(id),
                          devis_id              INTEGER       UNIQUE REFERENCES devis(id),
                          date_commande         DATE          NOT NULL DEFAULT CURRENT_DATE,
                          etat                  VARCHAR(25)   NOT NULL DEFAULT 'EN_ATTENTE'
                              CHECK (etat IN ('EN_ATTENTE', 'CONFIRMEE', 'EN_PREPARATION',
                                              'PARTIELLEMENT_LIVREE', 'LIVREE', 'FACTUREE', 'ANNULEE')),
                          adresse_livraison_id  INTEGER       REFERENCES adresse_client(id),
                          adresse_facturation_id INTEGER      REFERENCES adresse_client(id),
                          conditions_livraison  TEXT,
                          conditions_paiement   TEXT,
                          total_ht              NUMERIC(12,2) NOT NULL DEFAULT 0,
                          total_tva             NUMERIC(12,2) NOT NULL DEFAULT 0,
                          total_ttc             NUMERIC(12,2) NOT NULL DEFAULT 0,
                          created_at            TIMESTAMP     NOT NULL DEFAULT now(),
                          updated_at            TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE TABLE commande_ligne (
                                id                 SERIAL PRIMARY KEY,
                                commande_id        INTEGER       NOT NULL REFERENCES commande(id) ON DELETE CASCADE,
                                produit_id         INTEGER       REFERENCES produit(id),
                                service_id         INTEGER       REFERENCES service(id),
                                designation        VARCHAR(255)  NOT NULL,
                                quantite_commandee INTEGER       NOT NULL CHECK (quantite_commandee > 0),
                                quantite_livree    INTEGER       NOT NULL DEFAULT 0,
                                prix_unitaire      NUMERIC(12,2) NOT NULL CHECK (prix_unitaire >= 0),
                                remise             NUMERIC(5,2)  NOT NULL DEFAULT 0 CHECK (remise BETWEEN 0 AND 100),
                                taux_tva           NUMERIC(5,2)  NOT NULL CHECK (taux_tva BETWEEN 0 AND 100),
                                total_ht           NUMERIC(12,2) NOT NULL,
                                etat               VARCHAR(20)   NOT NULL DEFAULT 'EN_ATTENTE'
                                    CHECK (etat IN ('EN_ATTENTE', 'DISPONIBLE', 'PARTIELLE', 'LIVREE', 'INDISPONIBLE')),
                                CHECK ((produit_id IS NULL) <> (service_id IS NULL)),
                                CHECK (quantite_livree BETWEEN 0 AND quantite_commandee)
);

CREATE INDEX idx_commande_client ON commande(client_id);
CREATE INDEX idx_commande_etat ON commande(etat);
CREATE INDEX idx_commande_ligne_commande ON commande_ligne(commande_id);
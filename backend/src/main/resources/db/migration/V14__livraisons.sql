CREATE SEQUENCE seq_bon_livraison START 1;

CREATE TABLE bon_livraison (
                               id                SERIAL PRIMARY KEY,
                               numero            VARCHAR(30)  NOT NULL UNIQUE,
                               commande_id       INTEGER      NOT NULL REFERENCES commande(id),
                               date_livraison    DATE         NOT NULL DEFAULT CURRENT_DATE,
                               adresse_livraison VARCHAR(500) NOT NULL,
                               created_at        TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE TABLE bon_livraison_ligne (
                                     id                SERIAL PRIMARY KEY,
                                     bon_livraison_id  INTEGER NOT NULL REFERENCES bon_livraison(id) ON DELETE CASCADE,
                                     commande_ligne_id INTEGER NOT NULL REFERENCES commande_ligne(id),
                                     quantite_livree   INTEGER NOT NULL CHECK (quantite_livree > 0)
);

CREATE TABLE prestation (
                            id                SERIAL PRIMARY KEY,
                            commande_ligne_id INTEGER NOT NULL REFERENCES commande_ligne(id),
                            date_prestation   DATE    NOT NULL DEFAULT CURRENT_DATE,
                            quantite          INTEGER NOT NULL CHECK (quantite > 0),
                            description       TEXT,
                            created_at        TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_bl_commande ON bon_livraison(commande_id);
CREATE INDEX idx_bl_ligne_bl ON bon_livraison_ligne(bon_livraison_id);
CREATE INDEX idx_prestation_ligne ON prestation(commande_ligne_id);
CREATE TABLE mouvement_stock (
                                 id             SERIAL PRIMARY KEY,
                                 produit_id     INTEGER     NOT NULL REFERENCES produit(id),
                                 date_mouvement TIMESTAMP   NOT NULL DEFAULT now(),
                                 nature         VARCHAR(15) NOT NULL CHECK (nature IN ('ENTREE', 'SORTIE', 'RETOUR', 'AJUSTEMENT')),
                                 quantite       INTEGER     NOT NULL,
                                 reference_type VARCHAR(30),
                                 reference_id   INTEGER,
                                 commentaire    VARCHAR(255),
                                 CHECK ((nature = 'AJUSTEMENT' AND quantite <> 0) OR (nature <> 'AJUSTEMENT' AND quantite > 0))
);

CREATE TABLE retour_client (
                               id          SERIAL PRIMARY KEY,
                               client_id   INTEGER   NOT NULL REFERENCES client(id),
                               commande_id INTEGER   REFERENCES commande(id),
                               date_retour DATE      NOT NULL DEFAULT CURRENT_DATE,
                               motif       TEXT      NOT NULL,
                               created_at  TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE retour_ligne (
                              id         SERIAL PRIMARY KEY,
                              retour_id  INTEGER     NOT NULL REFERENCES retour_client(id) ON DELETE CASCADE,
                              produit_id INTEGER     NOT NULL REFERENCES produit(id),
                              quantite   INTEGER     NOT NULL CHECK (quantite > 0),
                              etat       VARCHAR(25) NOT NULL CHECK (etat IN ('BON_ETAT', 'ENDOMMAGE', 'NON_COMMERCIALISABLE')),
                              reintegre  BOOLEAN     NOT NULL DEFAULT FALSE
);

CREATE TABLE inventaire (
                            id              SERIAL PRIMARY KEY,
                            date_inventaire DATE        NOT NULL DEFAULT CURRENT_DATE,
                            statut          VARCHAR(15) NOT NULL DEFAULT 'EN_COURS' CHECK (statut IN ('EN_COURS', 'VALIDE')),
                            commentaire     VARCHAR(255),
                            created_at      TIMESTAMP   NOT NULL DEFAULT now()
);

CREATE TABLE inventaire_ligne (
                                  id                SERIAL PRIMARY KEY,
                                  inventaire_id     INTEGER NOT NULL REFERENCES inventaire(id) ON DELETE CASCADE,
                                  produit_id        INTEGER NOT NULL REFERENCES produit(id),
                                  quantite_theorique INTEGER NOT NULL,
                                  quantite_reelle   INTEGER NOT NULL CHECK (quantite_reelle >= 0),
                                  ecart             INTEGER GENERATED ALWAYS AS (quantite_reelle - quantite_theorique) STORED,
                                  UNIQUE (inventaire_id, produit_id)
);

CREATE INDEX idx_mvt_produit ON mouvement_stock(produit_id, date_mouvement);
CREATE INDEX idx_retour_ligne_retour ON retour_ligne(retour_id);
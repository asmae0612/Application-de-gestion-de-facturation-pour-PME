CREATE TABLE client (
                        id         SERIAL PRIMARY KEY,
                        code       VARCHAR(30)  NOT NULL UNIQUE,
                        type       VARCHAR(20)  NOT NULL CHECK (type IN ('PARTICULIER', 'PROFESSIONNEL')),
                        nom        VARCHAR(150) NOT NULL,
                        prenom     VARCHAR(100),
                        email      VARCHAR(150),
                        telephone  VARCHAR(30),
                        adresse    VARCHAR(255),
                        ville      VARCHAR(100),
                        pays       VARCHAR(100) NOT NULL DEFAULT 'Maroc'
);

CREATE SEQUENCE IF NOT EXISTS seq_client START 1;

ALTER TABLE client
    ADD COLUMN IF NOT EXISTS ice             VARCHAR(20),
    ADD COLUMN IF NOT EXISTS delai_paiement  INTEGER      NOT NULL DEFAULT 30 CHECK (delai_paiement >= 0),
    ADD COLUMN IF NOT EXISTS remise          NUMERIC(5,2) NOT NULL DEFAULT 0 CHECK (remise BETWEEN 0 AND 100),
    ADD COLUMN IF NOT EXISTS plafond_encours NUMERIC(12,2) CHECK (plafond_encours IS NULL OR plafond_encours >= 0),
    ADD COLUMN IF NOT EXISTS actif           BOOLEAN      NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS created_at      TIMESTAMP    NOT NULL DEFAULT now(),
    ADD COLUMN IF NOT EXISTS updated_at      TIMESTAMP    NOT NULL DEFAULT now();

CREATE TABLE adresse_client (
                                id          SERIAL PRIMARY KEY,
                                client_id   INTEGER      NOT NULL REFERENCES client(id) ON DELETE CASCADE,
                                type        VARCHAR(20)  NOT NULL CHECK (type IN ('FACTURATION', 'LIVRAISON')),
                                libelle     VARCHAR(100),
                                rue         VARCHAR(255) NOT NULL,
                                ville       VARCHAR(100) NOT NULL,
                                code_postal VARCHAR(20),
                                pays        VARCHAR(100) NOT NULL DEFAULT 'Maroc',
                                par_defaut  BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE contact_client (
                                id        SERIAL PRIMARY KEY,
                                client_id INTEGER      NOT NULL REFERENCES client(id) ON DELETE CASCADE,
                                nom       VARCHAR(100) NOT NULL,
                                prenom    VARCHAR(100),
                                fonction  VARCHAR(100),
                                email     VARCHAR(150),
                                telephone VARCHAR(30),
                                principal BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_adresse_client_client ON adresse_client(client_id);
CREATE INDEX idx_contact_client_client ON contact_client(client_id);
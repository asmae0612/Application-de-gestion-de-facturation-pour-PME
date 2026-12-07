-- Colonne utilisée par FactureService (sans effet si elle existe déjà)
ALTER TABLE facture ADD COLUMN IF NOT EXISTS montant_paye NUMERIC(12,2) NOT NULL DEFAULT 0;

-- Colonnes utilisées par le code du litige (sans effet si elles existent déjà)
ALTER TABLE litige ADD COLUMN IF NOT EXISTS client_id  INT REFERENCES client(id);
ALTER TABLE litige ADD COLUMN IF NOT EXISTS decision   VARCHAR(40);
ALTER TABLE litige ADD COLUMN IF NOT EXISTS ouvert_par INT;

-- Pièces justificatives
CREATE TABLE IF NOT EXISTS litige_piece (
                                            id          SERIAL PRIMARY KEY,
                                            litige_id   INT          NOT NULL REFERENCES litige(id) ON DELETE CASCADE,
    nom_fichier VARCHAR(255) NOT NULL,
    chemin      VARCHAR(500) NOT NULL,
    date_ajout  TIMESTAMP    NOT NULL DEFAULT NOW()
    );

-- Historique des échanges et décisions
CREATE TABLE IF NOT EXISTS litige_historique (
                                                 id          SERIAL PRIMARY KEY,
                                                 litige_id   INT       NOT NULL REFERENCES litige(id) ON DELETE CASCADE,
    date_action TIMESTAMP NOT NULL DEFAULT NOW(),
    auteur_id   INT,
    ancien_etat VARCHAR(30),
    nouvel_etat VARCHAR(30),
    decision    VARCHAR(40),
    commentaire TEXT
    );
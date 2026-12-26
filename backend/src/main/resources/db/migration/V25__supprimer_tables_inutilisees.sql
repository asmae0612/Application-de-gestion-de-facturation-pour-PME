DROP TABLE IF EXISTS ligne_grille_tarifaire;
ALTER TABLE client DROP COLUMN IF EXISTS grille_tarifaire_id;
DROP TABLE IF EXISTS grille_tarifaire;

CREATE TABLE IF NOT EXISTS audit_log (
                                         id SERIAL PRIMARY KEY,
                                         utilisateur_id INTEGER REFERENCES utilisateur(id) ON DELETE SET NULL,
    action VARCHAR(50) NOT NULL,
    entite VARCHAR(100) NOT NULL,
    entite_id VARCHAR(100),
    details JSONB,
    adresse_ip VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE INDEX IF NOT EXISTS idx_audit_log_utilisateur_id ON audit_log(utilisateur_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_entite ON audit_log(entite, entite_id);
CREATE INDEX IF NOT EXISTS idx_audit_log_created_at ON audit_log(created_at);
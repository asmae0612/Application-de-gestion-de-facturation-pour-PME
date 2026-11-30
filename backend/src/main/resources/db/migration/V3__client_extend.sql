CREATE TABLE client (
                        id         SERIAL PRIMARY KEY,
                        code       VARCHAR(30)  NOT NULL UNIQUE,
                        type       VARCHAR(20)  NOT NULL CHECK (type IN ('PARTICULIER', 'PROFESSIONNEL')),
                        nom        VARCHAR(150) NOT NULL,
                        prenom     VARCHAR(100),
                        email      V#DataSourceSettings#
                            #LocalDataSource: facturation@localhost
#BEGIN#
<data-source source="LOCAL" name="facturation@localhost" uuid="ee9d9287-7af8-4bc7-987a-2f9ee8e2c5e6"><database-info product="PostgreSQL" version="16.16 (Debian 16.16-1.pgdg13+1)" jdbc-version="4.2" driver-name="PostgreSQL JDBC Driver" driver-version="42.7.13" dbms="POSTGRES" exact-version="16.16" exact-driver-version="42.7"><identifier-quote-string>&quot;</identifier-quote-string></database-info><case-sensitivity plain-identifiers="lower" quoted-identifiers="exact"/><driver-ref>postgresql</driver-ref><synchronize>true</synchronize><jdbc-driver>org.postgresql.Driver</jdbc-driver><jdbc-url>jdbc:postgresql://localhost:5433/facturation</jdbc-url><jdbc-additional-properties><property name="com.intellij.clouds.kubernetes.db.host.port"/><property name="com.intellij.clouds.kubernetes.db.enabled" value="false"/><property name="com.intellij.clouds.kubernetes.db.container.port"/></jdbc-additional-properties><secret-storage>master_key</secret-storage><user-name>admin</user-name><schema-mapping><introspection-scope><node kind="database" qname="@"><node kind="schema" qname="@"/></node></introspection-scope></schema-mapping><working-dir>$ProjectFileDir$</working-dir></data-source>
#END#

ARCHAR(150),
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
CREATE TABLE client (
                        id          SERIAL PRIMARY KEY,
                        code        VARCHAR(20) UNIQUE NOT NULL,
                        type        VARCHAR(20) NOT NULL,
                        nom         VARCHAR(150) NOT NULL,
                        email       VARCHAR(150),
                        telephone   VARCHAR(30),
                        adresse     VARCHAR(255)
);
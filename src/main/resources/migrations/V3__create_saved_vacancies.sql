CREATE TABLE saved_vacancy (
                               id BIGSERIAL PRIMARY KEY,
                               user_id BIGINT NOT NULL,
                               external_id VARCHAR(255),
                               source VARCHAR(255),
                               source_url VARCHAR(1000) NOT NULL,
                               position VARCHAR(500),
                               company_name VARCHAR(500),
                               location VARCHAR(255),
                               remote BOOLEAN NOT NULL DEFAULT FALSE,
                               work_format VARCHAR(50),
                               salary_from NUMERIC(19, 2),
                               salary_to NUMERIC(19, 2),
                               currency VARCHAR(20),
                               salary_gross BOOLEAN,
                               experience VARCHAR(255),
                               employment VARCHAR(255),
                               schedule VARCHAR(255),
                               requirements TEXT,
                               responsibilities TEXT,
                               description TEXT,
                               match_score NUMERIC(5, 2),
                               match_category VARCHAR(100),
                               status VARCHAR(50) NOT NULL DEFAULT 'SAVED',
                               notes TEXT,
                               next_action_at TIMESTAMP,
                               saved_at TIMESTAMP NOT NULL,
                               updated_at TIMESTAMP NOT NULL,

                               CONSTRAINT fk_saved_vacancy_user
                                   FOREIGN KEY (user_id)
                                       REFERENCES users (id)
                                       ON DELETE CASCADE,

                               CONSTRAINT uq_saved_vacancy_user_source_url
                                   UNIQUE (user_id, source_url)
);

CREATE TABLE saved_vacancy_skills (
                                      saved_vacancy_id BIGINT NOT NULL,
                                      skill VARCHAR(255) NOT NULL,

                                      CONSTRAINT fk_saved_vacancy_skills
                                          FOREIGN KEY (saved_vacancy_id)
                                              REFERENCES saved_vacancy (id)
                                              ON DELETE CASCADE
);

CREATE INDEX idx_saved_vacancy_user_id
    ON saved_vacancy (user_id);

CREATE INDEX idx_saved_vacancy_status
    ON saved_vacancy (status);

CREATE INDEX idx_saved_vacancy_saved_at
    ON saved_vacancy (saved_at);
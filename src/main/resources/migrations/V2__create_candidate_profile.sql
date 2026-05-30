CREATE TABLE candidate_profile (
                                   id BIGSERIAL PRIMARY KEY,
                                   user_id BIGINT NOT NULL UNIQUE,
                                   desired_position VARCHAR(255),
                                   level VARCHAR(100),
                                   location VARCHAR(255),
                                   preferred_work_format VARCHAR(50) NOT NULL DEFAULT 'UNKNOWN',
                                   expected_salary NUMERIC(19, 2),
                                   remote_required BOOLEAN NOT NULL DEFAULT FALSE,
                                   salary_required BOOLEAN NOT NULL DEFAULT FALSE,

                                   CONSTRAINT fk_candidate_profile_user
                                       FOREIGN KEY (user_id)
                                           REFERENCES users (id)
                                           ON DELETE CASCADE
);

CREATE TABLE candidate_profile_required_skills (
                                                   candidate_profile_id BIGINT NOT NULL,
                                                   skill VARCHAR(255) NOT NULL,

                                                   CONSTRAINT fk_candidate_profile_required_skills
                                                       FOREIGN KEY (candidate_profile_id)
                                                           REFERENCES candidate_profile (id)
                                                           ON DELETE CASCADE
);

CREATE TABLE candidate_profile_optional_skills (
                                                   candidate_profile_id BIGINT NOT NULL,
                                                   skill VARCHAR(255) NOT NULL,

                                                   CONSTRAINT fk_candidate_profile_optional_skills
                                                       FOREIGN KEY (candidate_profile_id)
                                                           REFERENCES candidate_profile (id)
                                                           ON DELETE CASCADE
);

CREATE TABLE candidate_profile_excluded_keywords (
                                                     candidate_profile_id BIGINT NOT NULL,
                                                     keyword VARCHAR(255) NOT NULL,

                                                     CONSTRAINT fk_candidate_profile_excluded_keywords
                                                         FOREIGN KEY (candidate_profile_id)
                                                             REFERENCES candidate_profile (id)
                                                             ON DELETE CASCADE
);

CREATE INDEX idx_candidate_profile_user_id
    ON candidate_profile (user_id);

CREATE INDEX idx_candidate_profile_required_skills_profile_id
    ON candidate_profile_required_skills (candidate_profile_id);

CREATE INDEX idx_candidate_profile_optional_skills_profile_id
    ON candidate_profile_optional_skills (candidate_profile_id);

CREATE INDEX idx_candidate_profile_excluded_keywords_profile_id
    ON candidate_profile_excluded_keywords (candidate_profile_id);
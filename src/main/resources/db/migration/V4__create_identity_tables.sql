CREATE TABLE identity_users (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    locked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_identity_users PRIMARY KEY (id),
    CONSTRAINT uq_identity_users_username UNIQUE (username),
    CONSTRAINT ck_identity_users_username_format CHECK (username ~ '^[a-z][a-z0-9._-]{2,63}$'),
    CONSTRAINT ck_identity_users_password_hash_encoded CHECK (password_hash ~ '^\{[A-Za-z0-9@_.-]+\}.+$'),
    CONSTRAINT ck_identity_users_password_hash_not_plain CHECK (password_hash NOT LIKE '{noop}%')
);

CREATE TABLE identity_roles (
    code VARCHAR(40) NOT NULL,
    description VARCHAR(200) NOT NULL,
    CONSTRAINT pk_identity_roles PRIMARY KEY (code),
    CONSTRAINT ck_identity_roles_code_format CHECK (code ~ '^[A-Z][A-Z0-9_]{1,39}$')
);

CREATE TABLE identity_role_capabilities (
    role_code VARCHAR(40) NOT NULL,
    capability VARCHAR(100) NOT NULL,
    CONSTRAINT pk_identity_role_capabilities PRIMARY KEY (role_code, capability),
    CONSTRAINT fk_identity_role_capabilities_role FOREIGN KEY (role_code) REFERENCES identity_roles (code),
    CONSTRAINT ck_identity_role_capabilities_format CHECK (capability ~ '^[a-z]+(:[a-z]+){2,3}$')
);

CREATE TABLE identity_user_roles (
    user_id BIGINT NOT NULL,
    role_code VARCHAR(40) NOT NULL,
    CONSTRAINT pk_identity_user_roles PRIMARY KEY (user_id, role_code),
    CONSTRAINT fk_identity_user_roles_user FOREIGN KEY (user_id) REFERENCES identity_users (id),
    CONSTRAINT fk_identity_user_roles_role FOREIGN KEY (role_code) REFERENCES identity_roles (code)
);

CREATE INDEX ix_identity_user_roles_role_code ON identity_user_roles (role_code);
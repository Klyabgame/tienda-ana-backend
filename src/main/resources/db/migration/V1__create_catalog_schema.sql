CREATE EXTENSION IF NOT EXISTS unaccent;

CREATE TABLE category (
    id   uuid         PRIMARY KEY,
    slug varchar(80)  NOT NULL,
    name varchar(80)  NOT NULL,
    CONSTRAINT uq_category_slug UNIQUE (slug)
);

CREATE TABLE product (
    id          uuid                              PRIMARY KEY,
    slug        varchar(120)                      NOT NULL,
    name        varchar(160) COLLATE "es-x-icu"   NOT NULL,
    description text                              NOT NULL,
    price       numeric(10, 2)                    NOT NULL,
    category_id uuid                              NOT NULL,
    featured    boolean                           NOT NULL DEFAULT false,
    created_at  timestamptz                       NOT NULL,
    CONSTRAINT uq_product_slug UNIQUE (slug),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id),
    CONSTRAINT ck_product_price CHECK (price >= 0)
);

CREATE INDEX idx_product_category_id ON product (category_id);
CREATE INDEX idx_product_featured_name ON product (featured DESC, name);
CREATE INDEX idx_product_price_name ON product (price, name);
CREATE INDEX idx_product_name ON product (name);

CREATE TABLE product_image (
    product_id uuid         NOT NULL,
    position   integer      NOT NULL,
    url        varchar(255) NOT NULL,
    PRIMARY KEY (product_id, position),
    CONSTRAINT fk_product_image_product FOREIGN KEY (product_id) REFERENCES product (id) ON DELETE CASCADE,
    CONSTRAINT ck_product_image_position CHECK (position >= 0)
);

CREATE TABLE variant (
    id          uuid           PRIMARY KEY,
    product_id  uuid           NOT NULL,
    kind        varchar(10)    NOT NULL,
    label       varchar(60)    NOT NULL,
    stock       integer        NOT NULL DEFAULT 0,
    color_hex   varchar(7),
    price_delta numeric(10, 2),
    position    integer        NOT NULL,
    CONSTRAINT fk_variant_product FOREIGN KEY (product_id) REFERENCES product (id) ON DELETE CASCADE,
    CONSTRAINT uq_variant_product_label UNIQUE (product_id, label),
    CONSTRAINT ck_variant_kind CHECK (kind IN ('SIZE', 'COLOR', 'VOLUME')),
    CONSTRAINT ck_variant_stock CHECK (stock >= 0),
    CONSTRAINT ck_variant_color_hex CHECK (color_hex IS NULL OR (kind = 'COLOR' AND color_hex ~ '^#[0-9a-fA-F]{6}$'))
);

CREATE INDEX idx_variant_product_id ON variant (product_id, position);

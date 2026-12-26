ALTER TABLE product_image ADD COLUMN file_id uuid;
ALTER TABLE product_image ALTER COLUMN url DROP NOT NULL;
ALTER TABLE product_image
    ADD CONSTRAINT ck_product_image_source CHECK ((url IS NULL) <> (file_id IS NULL));

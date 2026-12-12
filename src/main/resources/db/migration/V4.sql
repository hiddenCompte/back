DROP TABLE product_categories;
DROP TABLE categories;

CREATE TABLE categories (
  id         BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  name       VARCHAR(100) NOT NULL,
  sort_order INT          NOT NULL DEFAULT 0,
  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  PRIMARY KEY (id),
  UNIQUE KEY uq_categories_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

ALTER TABLE products
  ADD COLUMN category_id BINARY(16) NULL AFTER description,
  ADD KEY idx_products_category (company_id, category_id),
  ADD CONSTRAINT fk_products_category FOREIGN KEY (category_id)
      REFERENCES categories(id) ON DELETE RESTRICT;

INSERT INTO categories (name, sort_order) VALUES
  ('Vêtements', 1), ('Chaussures', 2), ('Accessoires', 3),
  ('Beauté', 4), ('Électronique', 5), ('Maison', 6);
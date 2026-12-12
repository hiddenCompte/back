
-- =====================================================================
-- Flyway migration V2 : noyau de l'application (MySQL 8.0.16+)
--
-- Sections couvertes :
--   1. Entreprise (1 propriétaire = 1 entreprise)
--   2. Membres, rôles et permissions
--   3. Produits (images, prix, stock, emballage, description)
--   4. Catégories (association produits <-> catégories)
--   5. Commandes (pending par défaut, abandonnée / archivée / supprimée)
--   6. Livraison
--
-- Conventions :
--   * ids en BINARY(16) (UUID), comme users.id
--   * montants en DECIMAL(14,3) (TND = millimes)
--   * statuts en VARCHAR + CHECK (à mapper en @Enumerated(STRING))
--   * pas de trigger : la logique métier est dans les services Spring
--   * multi-tenant : chaque table métier porte un company_id
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. ENTREPRISE
-- ---------------------------------------------------------------------
CREATE TABLE companies (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  owner_id    BINARY(16)   NOT NULL,           -- le propriétaire (1 user = 1 entreprise)
  name        VARCHAR(150) NOT NULL,
  slug        VARCHAR(100) NOT NULL,           -- identifiant public (boutique en ligne)
  tax_id      VARCHAR(50)  NULL,               -- matricule fiscal
  email       VARCHAR(254) NULL,
  phone       VARCHAR(30)  NULL,
  address     VARCHAR(255) NULL,
  city        VARCHAR(100) NULL,
  governorate VARCHAR(100) NULL,
  currency    CHAR(3)      NOT NULL DEFAULT 'TND',
  logo_url    VARCHAR(500) NULL,
  is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_companies_slug (slug),
  UNIQUE KEY uq_companies_owner (owner_id),
  CONSTRAINT fk_companies_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 2. MEMBRES, RÔLES ET PERMISSIONS
--
-- Un membre est un user "employé" : on réutilise la table users (une seule
-- authentification, Spring Session inchangé). On ajoute donc à users :
--   username, first_name, last_name, phone, et on rend email facultatif
--   (un membre se connecte avec son nom d'utilisateur).
-- Pour un membre, users.role (NOT NULL) peut valoir par exemple 'MEMBER'.
-- ---------------------------------------------------------------------
ALTER TABLE users
  MODIFY COLUMN email VARCHAR(254) NULL,
  ADD COLUMN username   VARCHAR(50)  NULL AFTER email,
  ADD COLUMN first_name VARCHAR(100) NULL,
  ADD COLUMN last_name  VARCHAR(100) NULL,
  ADD COLUMN phone      VARCHAR(30)  NULL,
  ADD UNIQUE KEY uq_users_username (username),
  ADD CONSTRAINT ck_users_login CHECK (email IS NOT NULL OR username IS NOT NULL);

-- Catalogue global des actions de la plateforme
CREATE TABLE permissions (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  code        VARCHAR(100) NOT NULL,           -- ex: orders.confirm
  module_name VARCHAR(50)  NOT NULL,
  action_name VARCHAR(50)  NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_permissions_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Rôles créés par le propriétaire (Vendeur, Magasinier, Livreur...)
CREATE TABLE roles (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id  BINARY(16)   NOT NULL,
  name        VARCHAR(80)  NOT NULL,
  description VARCHAR(255) NULL,
  created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_roles_company_name (company_id, name),
  CONSTRAINT fk_roles_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE role_permissions (
  role_id       BINARY(16) NOT NULL,
  permission_id BINARY(16) NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  CONSTRAINT fk_rp_role       FOREIGN KEY (role_id)       REFERENCES roles(id)       ON DELETE CASCADE,
  CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Rattache un user (membre) à une entreprise avec son rôle.
-- Le propriétaire n'est PAS ici : il est dans companies.owner_id et a tous les droits.
CREATE TABLE company_members (
  id         BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id BINARY(16)   NOT NULL,
  user_id    BINARY(16)   NOT NULL,
  role_id    BINARY(16)   NOT NULL,
  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  created_by BINARY(16)   NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_members_user (user_id),         -- un membre appartient à une seule entreprise
  KEY idx_members_company (company_id),
  CONSTRAINT fk_members_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
  CONSTRAINT fk_members_user    FOREIGN KEY (user_id)    REFERENCES users(id)     ON DELETE CASCADE,
  CONSTRAINT fk_members_role    FOREIGN KEY (role_id)    REFERENCES roles(id)     ON DELETE RESTRICT,
  CONSTRAINT fk_members_creator FOREIGN KEY (created_by) REFERENCES users(id)     ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 3. PRODUITS
-- ---------------------------------------------------------------------
CREATE TABLE products (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id  BINARY(16)   NOT NULL,
  name        VARCHAR(200) NOT NULL,
  description TEXT         NULL,                 -- description en paragraphe

  -- Prix
  price_before_discount DECIMAL(14,3) NULL,      -- prix barré (avant remise)
  price                 DECIMAL(14,3) NOT NULL DEFAULT 0,   -- prix de vente
  cost                  DECIMAL(14,3) NOT NULL DEFAULT 0,   -- coût d'achat / revient
  delivery_fee          DECIMAL(14,3) NOT NULL DEFAULT 0,   -- frais de livraison facturés au client
  delivery_cost         DECIMAL(14,3) NOT NULL DEFAULT 0,   -- coût de livraison payé au transporteur

  -- Stock
  track_stock         BOOLEAN NOT NULL DEFAULT TRUE,
  stock_quantity      INT     NOT NULL DEFAULT 0,   -- quantité disponible
  low_stock_threshold INT     NOT NULL DEFAULT 0,   -- alerte si stock <= seuil
  damaged_quantity    INT     NOT NULL DEFAULT 0,   -- stock endommagé

  -- Emballage
  allow_open_before_payment BOOLEAN      NOT NULL DEFAULT FALSE,  -- ouverture du colis avant paiement
  is_fragile                BOOLEAN      NOT NULL DEFAULT FALSE,  -- manipulation soigneuse
  packaging_note            VARCHAR(500) NULL,

  is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
  created_by BINARY(16)   NULL,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_products_company (company_id, is_active),
  CONSTRAINT fk_products_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
  CONSTRAINT fk_products_creator FOREIGN KEY (created_by) REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT ck_products_prices  CHECK (price >= 0 AND cost >= 0 AND delivery_fee >= 0 AND delivery_cost >= 0),
  CONSTRAINT ck_products_discount CHECK (price_before_discount IS NULL OR price_before_discount >= price),
  CONSTRAINT ck_products_stock   CHECK (stock_quantity >= 0 AND low_stock_threshold >= 0 AND damaged_quantity >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_images (
  id         BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  product_id BINARY(16)   NOT NULL,
  url        VARCHAR(500) NOT NULL,
  is_main    BOOLEAN      NOT NULL DEFAULT FALSE,
  sort_order INT          NOT NULL DEFAULT 0,
  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_images_product (product_id, sort_order),
  CONSTRAINT fk_images_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Journal des mouvements de stock (historique et traçabilité).
-- quantity est signée : + entrée, - sortie.
CREATE TABLE stock_movements (
  id            BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id    BINARY(16)   NOT NULL,
  product_id    BINARY(16)   NOT NULL,
  movement_type VARCHAR(20)  NOT NULL,
  quantity      INT          NOT NULL,
  order_id      BINARY(16)   NULL,                -- renseigné pour sale / sale_cancel / return
  note          VARCHAR(255) NULL,
  created_by    BINARY(16)   NULL,
  created_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_movements_product (product_id, created_at),
  KEY idx_movements_company (company_id, created_at),
  CONSTRAINT fk_mov_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
  CONSTRAINT fk_mov_product FOREIGN KEY (product_id) REFERENCES products(id)  ON DELETE CASCADE,
  CONSTRAINT fk_mov_creator FOREIGN KEY (created_by) REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT ck_mov_type CHECK (movement_type IN
    ('initial','sale','sale_cancel','return','adjustment','damage')),
  CONSTRAINT ck_mov_qty CHECK (quantity <> 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 4. CATÉGORIES
-- On crée la catégorie par son nom, puis on y ajoute des produits existants.
-- Un produit peut appartenir à plusieurs catégories (relation N—N).
-- ---------------------------------------------------------------------
CREATE TABLE categories (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id  BINARY(16)   NOT NULL,
  name        VARCHAR(150) NOT NULL,
  description VARCHAR(500) NULL,
  is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_categories_company_name (company_id, name),
  CONSTRAINT fk_categories_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product_categories (
  product_id  BINARY(16)   NOT NULL,
  category_id BINARY(16)   NOT NULL,
  added_at    TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (product_id, category_id),
  KEY idx_pc_category (category_id),
  CONSTRAINT fk_pc_product  FOREIGN KEY (product_id)  REFERENCES products(id)   ON DELETE CASCADE,
  CONSTRAINT fk_pc_category FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 5. COMMANDES
--
-- Statut : 'pending' par défaut, jusqu'à confirmation par le propriétaire.
-- 'abandoned' = commande commencée par le client mais non finalisée.
-- Archivage et suppression sont des DRAPEAUX indépendants du statut :
--   archived_at IS NOT NULL => commande archivée (garde son vrai statut)
--   deleted_at  IS NOT NULL => commande supprimée (suppression logique,
--                              récupérable, l'historique est conservé)
-- ---------------------------------------------------------------------
CREATE TABLE orders (
  id         BINARY(16)  NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id BINARY(16)  NOT NULL,
  number     VARCHAR(30) NOT NULL,                       -- ex: CMD-2026-00001
  source     VARCHAR(20) NOT NULL DEFAULT 'website',     -- website, facebook, instagram, manual
  status     VARCHAR(20) NOT NULL DEFAULT 'pending',

  -- Formulaire client
  customer_first_name VARCHAR(100) NOT NULL,
  customer_last_name  VARCHAR(100) NOT NULL,
  customer_phone      VARCHAR(30)  NOT NULL,

  -- Adresse de livraison (nécessaire pour livrer)
  shipping_address     VARCHAR(255) NULL,
  shipping_city        VARCHAR(100) NULL,
  shipping_governorate VARCHAR(100) NULL,
  notes                TEXT         NULL,

  -- Totaux
  subtotal     DECIMAL(14,3) NOT NULL DEFAULT 0,
  delivery_fee DECIMAL(14,3) NOT NULL DEFAULT 0,
  total        DECIMAL(14,3) NOT NULL DEFAULT 0,

  -- Confirmation par le propriétaire / un membre autorisé
  confirmed_at TIMESTAMP(6) NULL DEFAULT NULL,
  confirmed_by BINARY(16)   NULL,

  -- Archivage et suppression logique
  archived_at  TIMESTAMP(6) NULL DEFAULT NULL,
  archived_by  BINARY(16)   NULL,
  deleted_at   TIMESTAMP(6) NULL DEFAULT NULL,
  deleted_by   BINARY(16)   NULL,

  created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_orders_company_number (company_id, number),
  KEY idx_orders_list  (company_id, deleted_at, archived_at, status, created_at),
  KEY idx_orders_phone (company_id, customer_phone),
  CONSTRAINT fk_orders_company      FOREIGN KEY (company_id)   REFERENCES companies(id) ON DELETE CASCADE,
  CONSTRAINT fk_orders_confirmed_by FOREIGN KEY (confirmed_by) REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT fk_orders_archived_by  FOREIGN KEY (archived_by)  REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT fk_orders_deleted_by   FOREIGN KEY (deleted_by)   REFERENCES users(id)     ON DELETE SET NULL,
  CONSTRAINT ck_orders_status CHECK (status IN (
    'pending','confirmed','shipped','delivered','cancelled','abandoned','returned')),
  CONSTRAINT ck_orders_source CHECK (source IN ('website','facebook','instagram','manual'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_items (
  id         BINARY(16)    NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  order_id   BINARY(16)    NOT NULL,
  product_id BINARY(16)    NULL,                         -- NULL si le produit est supprimé
  name       VARCHAR(200)  NOT NULL,                     -- snapshot du nom
  unit_price DECIMAL(14,3) NOT NULL,                     -- snapshot du prix
  unit_cost  DECIMAL(14,3) NOT NULL DEFAULT 0,           -- snapshot du coût (calcul du bénéfice)
  quantity   INT           NOT NULL,
  total      DECIMAL(14,3) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_oi_order (order_id),
  KEY idx_oi_product (product_id),
  CONSTRAINT fk_oi_order   FOREIGN KEY (order_id)   REFERENCES orders(id)   ON DELETE CASCADE,
  CONSTRAINT fk_oi_product FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE SET NULL,
  CONSTRAINT ck_oi_qty CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE order_status_history (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  order_id    BINARY(16)   NOT NULL,
  from_status VARCHAR(20)  NULL,
  to_status   VARCHAR(20)  NOT NULL,
  note        VARCHAR(255) NULL,
  changed_by  BINARY(16)   NULL,                         -- NULL = action automatique / client
  created_at  TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_osh_order (order_id, created_at),
  CONSTRAINT fk_osh_order FOREIGN KEY (order_id)   REFERENCES orders(id) ON DELETE CASCADE,
  CONSTRAINT fk_osh_user  FOREIGN KEY (changed_by) REFERENCES users(id)  ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Compteur de numéros de commande par entreprise et par année.
-- Prochain numéro (dans le service, en transaction) :
--   INSERT INTO document_sequences (company_id, doc_type, doc_year, last_number)
--   VALUES (?, 'CMD', YEAR(NOW()), LAST_INSERT_ID(1))
--   ON DUPLICATE KEY UPDATE last_number = LAST_INSERT_ID(last_number + 1);
--   SELECT LAST_INSERT_ID();
CREATE TABLE document_sequences (
  company_id  BINARY(16)  NOT NULL,
  doc_type    VARCHAR(10) NOT NULL,
  doc_year    INT         NOT NULL,
  last_number INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (company_id, doc_type, doc_year),
  CONSTRAINT fk_seq_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 6. LIVRAISON
-- ---------------------------------------------------------------------
CREATE TABLE carriers (
  id                    BINARY(16)    NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id            BINARY(16)    NOT NULL,
  name                  VARCHAR(100)  NOT NULL,           -- Aramex, First Delivery, La Poste...
  phone                 VARCHAR(30)   NULL,
  default_fee           DECIMAL(14,3) NOT NULL DEFAULT 0, -- tarif habituel du transporteur
  tracking_url_template VARCHAR(500)  NULL,               -- ex: https://.../track/{tracking}
  is_active             BOOLEAN       NOT NULL DEFAULT TRUE,
  created_at            TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at            TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  UNIQUE KEY uq_carriers_company_name (company_id, name),
  CONSTRAINT fk_carriers_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE deliveries (
  id              BINARY(16)    NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  company_id      BINARY(16)    NOT NULL,
  order_id        BINARY(16)    NOT NULL,
  carrier_id      BINARY(16)    NULL,
  tracking_number VARCHAR(100)  NULL,
  status          VARCHAR(20)   NOT NULL DEFAULT 'pending',
  delivery_fee    DECIMAL(14,3) NOT NULL DEFAULT 0,       -- facturé au client
  delivery_cost   DECIMAL(14,3) NOT NULL DEFAULT 0,       -- payé au transporteur
  cod_amount      DECIMAL(14,3) NOT NULL DEFAULT 0,       -- montant à encaisser à la livraison
  cod_collected   BOOLEAN       NOT NULL DEFAULT FALSE,   -- encaissé par le livreur
  cod_settled_at  TIMESTAMP(6)  NULL DEFAULT NULL,        -- reversé par le transporteur
  attempts        INT           NOT NULL DEFAULT 0,
  shipped_at      TIMESTAMP(6)  NULL DEFAULT NULL,
  delivered_at    TIMESTAMP(6)  NULL DEFAULT NULL,
  notes           VARCHAR(500)  NULL,
  created_at      TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  updated_at      TIMESTAMP(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_deliveries_order (order_id),
  KEY idx_deliveries_status (company_id, status),
  KEY idx_deliveries_tracking (tracking_number),
  CONSTRAINT fk_deliveries_company FOREIGN KEY (company_id) REFERENCES companies(id) ON DELETE CASCADE,
  CONSTRAINT fk_deliveries_order   FOREIGN KEY (order_id)   REFERENCES orders(id)    ON DELETE CASCADE,
  CONSTRAINT fk_deliveries_carrier FOREIGN KEY (carrier_id) REFERENCES carriers(id)  ON DELETE SET NULL,
  CONSTRAINT ck_deliveries_status CHECK (status IN (
    'pending','picked_up','in_transit','out_for_delivery','delivered','failed','returned'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE delivery_events (
  id          BINARY(16)   NOT NULL DEFAULT (UUID_TO_BIN(UUID())),
  delivery_id BINARY(16)   NOT NULL,
  status      VARCHAR(30)  NOT NULL,
  description VARCHAR(255) NULL,
  occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
  PRIMARY KEY (id),
  KEY idx_de_delivery (delivery_id, occurred_at),
  CONSTRAINT fk_de_delivery FOREIGN KEY (delivery_id) REFERENCES deliveries(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- 7. VUE : alertes de stock faible
-- ---------------------------------------------------------------------
CREATE VIEW v_low_stock_products AS
SELECT p.company_id,
       p.id AS product_id,
       p.name,
       p.stock_quantity,
       p.low_stock_threshold,
       p.damaged_quantity
  FROM products p
 WHERE p.track_stock = TRUE
   AND p.is_active   = TRUE
   AND p.stock_quantity <= p.low_stock_threshold;

-- ---------------------------------------------------------------------
-- 8. DONNÉES DE RÉFÉRENCE : catalogue des permissions (32)
-- ---------------------------------------------------------------------
INSERT INTO permissions (code, module_name, action_name) VALUES
  ('products.view',      'products',   'view'),
  ('products.create',    'products',   'create'),
  ('products.update',    'products',   'update'),
  ('products.delete',    'products',   'delete'),

  ('categories.view',    'categories', 'view'),
  ('categories.create',  'categories', 'create'),
  ('categories.update',  'categories', 'update'),
  ('categories.delete',  'categories', 'delete'),

  ('stock.view',         'stock',      'view'),
  ('stock.adjust',       'stock',      'adjust'),

  ('orders.view',        'orders',     'view'),
  ('orders.create',      'orders',     'create'),
  ('orders.update',      'orders',     'update'),
  ('orders.confirm',     'orders',     'confirm'),
  ('orders.cancel',      'orders',     'cancel'),
  ('orders.archive',     'orders',     'archive'),
  ('orders.restore',     'orders',     'restore'),
  ('orders.delete',      'orders',     'delete'),

  ('deliveries.view',    'deliveries', 'view'),
  ('deliveries.create',  'deliveries', 'create'),
  ('deliveries.update',  'deliveries', 'update'),
  ('deliveries.delete',  'deliveries', 'delete'),

  ('members.view',       'members',    'view'),
  ('members.create',     'members',    'create'),
  ('members.update',     'members',    'update'),
  ('members.delete',     'members',    'delete'),

  ('roles.view',         'roles',      'view'),
  ('roles.create',       'roles',      'create'),
  ('roles.update',       'roles',      'update'),
  ('roles.delete',       'roles',      'delete'),

  ('settings.view',      'settings',   'view'),
  ('settings.update',    'settings',   'update');

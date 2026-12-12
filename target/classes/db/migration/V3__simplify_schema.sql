
-- 2. Plus d'équipe : un seul acteur, le propriétaire
DROP TABLE company_members;
DROP TABLE role_permissions;
DROP TABLE roles;
DROP TABLE permissions;

-- 3. users revient à l'essentiel (email obligatoire)
ALTER TABLE users DROP CHECK ck_users_login;
ALTER TABLE users
  DROP INDEX uq_users_username,
  DROP COLUMN username,
  DROP COLUMN first_name,
  DROP COLUMN last_name,
  DROP COLUMN phone,
  MODIFY COLUMN email VARCHAR(254) NOT NULL;

-- 4. Colonnes "par qui" devenues inutiles (c'est toujours le propriétaire)
ALTER TABLE orders
  DROP FOREIGN KEY fk_orders_confirmed_by,
  DROP FOREIGN KEY fk_orders_archived_by,
  DROP FOREIGN KEY fk_orders_deleted_by;
ALTER TABLE orders
  DROP COLUMN confirmed_by,
  DROP COLUMN archived_by,
  DROP COLUMN deleted_by;

ALTER TABLE products DROP FOREIGN KEY fk_products_creator;
ALTER TABLE products DROP COLUMN created_by;

ALTER TABLE stock_movements DROP FOREIGN KEY fk_mov_creator;
ALTER TABLE stock_movements DROP COLUMN created_by;
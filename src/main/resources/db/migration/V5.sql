ALTER TABLE stock_movements DROP CHECK ck_mov_type;
ALTER TABLE stock_movements
  ADD CONSTRAINT ck_mov_type CHECK (movement_type IN
    ('initial','restock','sale','sale_cancel','return','adjustment','damage'));
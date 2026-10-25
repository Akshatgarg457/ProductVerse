-- Phase 16: variant-level inventory and stock reservations
-- Target: MySQL 8 (custommarket_db). Idempotency: run once; re-running fails on duplicate
-- columns/table, which is the intended signal that it was already applied.
--
-- Relationship to ddl-auto=update: dev boots create these same objects automatically
-- (Hibernate generates identical columns/types). This script exists for environments where
-- DDL is applied manually or reviewed before boot. Because the object names and column types
-- match what Hibernate generates, applying the script first and then booting with
-- ddl-auto=update produces no conflicting changes (Hibernate sees the columns and skips them).
--
-- Legacy rows: cart_items/order_items created before Phase 16 keep variant_id NULL. No
-- backfill is performed or possible — the selected variant was never recorded. Such rows
-- cannot be checked out (400 "Cart contains an item without a selected variant") and their
-- orders cannot be re-paid after a reservation release; they must be removed and re-added.

ALTER TABLE cart_items
    ADD COLUMN variant_id BIGINT NULL,
    ADD CONSTRAINT fk_cart_items_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (id);

ALTER TABLE order_items
    ADD COLUMN variant_id BIGINT NULL,
    ADD CONSTRAINT fk_order_items_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (id);

CREATE TABLE stock_reservations (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    variant_id  BIGINT       NOT NULL,
    quantity    INT          NOT NULL,
    status      VARCHAR(255) NOT NULL,
    expires_at  DATETIME(6)  NOT NULL,
    created_at  DATETIME(6)  NOT NULL,
    updated_at  DATETIME(6)  NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_stock_reservations_order_variant (order_id, variant_id),
    CONSTRAINT fk_stock_reservations_order
        FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_stock_reservations_variant
        FOREIGN KEY (variant_id) REFERENCES product_variants (id)
) ENGINE = InnoDB;

-- Verification after applying:
--   SHOW COLUMNS FROM cart_items LIKE 'variant_id';
--   SHOW COLUMNS FROM order_items LIKE 'variant_id';
--   SHOW CREATE TABLE stock_reservations;

-- ROLLBACK (destructive — read before running):
--
--   ALTER TABLE cart_items DROP FOREIGN KEY fk_cart_items_variant;
--   ALTER TABLE cart_items DROP COLUMN variant_id;
--   ALTER TABLE order_items DROP FOREIGN KEY fk_order_items_variant;
--   ALTER TABLE order_items DROP COLUMN variant_id;
--   DROP TABLE stock_reservations;
--
-- Implications:
--   1. Dropping the variant_id columns permanently loses the variant attribution of every
--      cart/order row created after this migration (size/color of past purchases). Legacy
--      NULL rows are unaffected — they never had attribution.
--   2. CRITICAL — stock reconciliation: reservations deduct product_variants.stock at
--      checkout. Before dropping stock_reservations, every ACTIVE reservation must be
--      resolved, or the deducted units are lost with no record to restore them from:
--        SELECT r.variant_id, SUM(r.quantity) FROM stock_reservations r
--         WHERE r.status = 'ACTIVE' GROUP BY r.variant_id;
--      Add each summed quantity back to product_variants.stock manually, then drop.
--   3. Rolling back also requires redeploying pre-Phase-16 application code; the Phase 16
--      entities reference these columns and will fail at boot without them.

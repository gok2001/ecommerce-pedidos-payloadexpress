ALTER TABLE produtos ADD versao BIGINT NOT NULL DEFAULT 0;
ALTER TABLE pedidos ADD subtotal DECIMAL(12,2);
ALTER TABLE pedidos ADD total DECIMAL(12,2);
-- Derive exact monetary amounts from the existing item price snapshots; do not invent dates or payments.
UPDATE pedidos SET subtotal = COALESCE((SELECT SUM(quantidade * preco_praticado) FROM itens_pedido WHERE pedido_numero = pedidos.numero), 0);
UPDATE pedidos SET total = subtotal;

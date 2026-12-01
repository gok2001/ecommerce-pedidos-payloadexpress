CREATE TABLE categorias (nome VARCHAR(80) PRIMARY KEY);
ALTER TABLE produtos ADD categoria VARCHAR(80);
ALTER TABLE produtos ADD imagem VARCHAR(500);
ALTER TABLE produtos ADD CONSTRAINT fk_produto_categoria FOREIGN KEY (categoria) REFERENCES categorias(nome);
ALTER TABLE clientes MODIFY COLUMN endereco VARCHAR(240) NULL;
ALTER TABLE clientes ADD criado_em TIMESTAMP(6);
ALTER TABLE pedidos ADD endereco_snapshot VARCHAR(500);
ALTER TABLE pedidos ADD criado_em TIMESTAMP(6);
ALTER TABLE itens_pedido ADD nome_produto VARCHAR(120);
ALTER TABLE itens_pedido ADD snapshot_reconstruido BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE itens_pedido SET nome_produto = (SELECT nome FROM produtos WHERE produtos.codigo = itens_pedido.produto_codigo), snapshot_reconstruido = TRUE;
CREATE TABLE usuarios (
 id VARCHAR(36) PRIMARY KEY, email VARCHAR(160) NOT NULL UNIQUE,
 senha_hash VARCHAR(100) NOT NULL, perfil VARCHAR(10) NOT NULL,
 nome VARCHAR(120) NOT NULL, cliente_documento VARCHAR(11) UNIQUE,
 ativo BOOLEAN NOT NULL, criado_em TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_usuario_cliente FOREIGN KEY(cliente_documento) REFERENCES clientes(documento)
);
CREATE TABLE pagamentos (
 id VARCHAR(36) PRIMARY KEY, pedido_numero VARCHAR(40) NOT NULL UNIQUE,
 metodo VARCHAR(10) NOT NULL, valor DECIMAL(12,2) NOT NULL,
 status VARCHAR(15) NOT NULL, referencia VARCHAR(100) NOT NULL, criado_em TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_pagamento_pedido FOREIGN KEY(pedido_numero) REFERENCES pedidos(numero)
);
CREATE TABLE movimentacoes_estoque (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, produto_codigo VARCHAR(40) NOT NULL,
 pedido_numero VARCHAR(40), tipo VARCHAR(15) NOT NULL, quantidade INTEGER NOT NULL,
 criado_em TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_mov_produto FOREIGN KEY(produto_codigo) REFERENCES produtos(codigo),
 CONSTRAINT fk_mov_pedido FOREIGN KEY(pedido_numero) REFERENCES pedidos(numero)
);
CREATE TABLE historico_pedido (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, pedido_numero VARCHAR(40) NOT NULL,
 status VARCHAR(20) NOT NULL, criado_em TIMESTAMP(6) NOT NULL,
 CONSTRAINT fk_hist_pedido FOREIGN KEY(pedido_numero) REFERENCES pedidos(numero)
);
CREATE TABLE checkout_idempotencia (
 usuario_id VARCHAR(36) NOT NULL, chave VARCHAR(36) NOT NULL,
 conteudo VARCHAR(64) NOT NULL, pedido_numero VARCHAR(40) NOT NULL UNIQUE,
 PRIMARY KEY(usuario_id, chave),
 CONSTRAINT fk_idem_usuario FOREIGN KEY(usuario_id) REFERENCES usuarios(id),
 CONSTRAINT fk_idem_pedido FOREIGN KEY(pedido_numero) REFERENCES pedidos(numero)
);
CREATE INDEX idx_pedidos_cliente ON pedidos(cliente_documento);
CREATE INDEX idx_pedidos_status ON pedidos(situacao_pedido);
CREATE INDEX idx_pagamentos_status ON pagamentos(status);

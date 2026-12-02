-- Execute uma única vez no banco MySQL já existente antes de iniciar a versão atualizada.
-- Faça backup do banco antes de aplicar esta migração.

ALTER TABLE pedidos
    ADD COLUMN endereco_entrega VARCHAR(500) NULL;

UPDATE pedidos p
JOIN clientes c ON c.documento = p.cliente_documento
SET p.endereco_entrega = c.endereco
WHERE p.endereco_entrega IS NULL;

ALTER TABLE pedidos
    MODIFY COLUMN endereco_entrega VARCHAR(500) NOT NULL;

CREATE TABLE usuarios (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    senha_hash VARCHAR(100) NOT NULL,
    perfil VARCHAR(20) NOT NULL,
    ativo BOOLEAN NOT NULL,
    cliente_documento VARCHAR(11) UNIQUE,
    CONSTRAINT fk_usuarios_cliente FOREIGN KEY (cliente_documento) REFERENCES clientes(documento)
);

CREATE TABLE pagamentos (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    pedido_numero VARCHAR(40) NOT NULL,
    tipo_pagamento VARCHAR(30) NOT NULL,
    situacao VARCHAR(20) NOT NULL,
    valor DECIMAL(12, 2) NOT NULL,
    comprovante VARCHAR(240),
    data_hora TIMESTAMP NOT NULL,
    CONSTRAINT fk_pagamentos_pedido FOREIGN KEY (pedido_numero) REFERENCES pedidos(numero)
);

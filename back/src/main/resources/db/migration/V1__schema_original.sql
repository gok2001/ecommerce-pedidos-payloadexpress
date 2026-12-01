CREATE TABLE IF NOT EXISTS produtos (
    codigo VARCHAR(40) NOT NULL PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    descricao VARCHAR(1000) NOT NULL,
    preco DECIMAL(12, 2) NOT NULL,
    quantidade_estoque INTEGER NOT NULL,
    ativo BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS clientes (
    documento VARCHAR(11) NOT NULL PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    telefone VARCHAR(20) NOT NULL,
    endereco VARCHAR(240) NOT NULL,
    ativo BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS pedidos (
    numero VARCHAR(40) NOT NULL PRIMARY KEY,
    cliente_documento VARCHAR(11) NOT NULL,
    data_pedido VARCHAR(10) NOT NULL,
    situacao_pedido VARCHAR(20) NOT NULL,
    situacao_pagamento VARCHAR(20) NOT NULL,
    tipo_pagamento VARCHAR(80),
    comprovante VARCHAR(240),
    CONSTRAINT fk_pedidos_cliente FOREIGN KEY (cliente_documento) REFERENCES clientes(documento)
);

CREATE TABLE IF NOT EXISTS itens_pedido (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    pedido_numero VARCHAR(40) NOT NULL,
    produto_codigo VARCHAR(40) NOT NULL,
    quantidade INTEGER NOT NULL,
    preco_praticado DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_itens_pedido FOREIGN KEY (pedido_numero) REFERENCES pedidos(numero) ON DELETE CASCADE,
    CONSTRAINT fk_itens_produto FOREIGN KEY (produto_codigo) REFERENCES produtos(codigo)
);

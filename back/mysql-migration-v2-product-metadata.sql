-- Execute uma única vez no MySQL existente antes de iniciar a versão integrada.
ALTER TABLE produtos ADD COLUMN categoria VARCHAR(80) NULL;
ALTER TABLE produtos ADD COLUMN imagem_url VARCHAR(500) NULL;

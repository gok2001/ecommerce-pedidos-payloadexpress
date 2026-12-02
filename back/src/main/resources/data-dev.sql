INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD001', 'Notebook Ultra 15', 'Notebook para produtividade, estudos e trabalho com excelente desempenho.', 4299.90, 6, TRUE, 'Informática', 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD001');
INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD002', 'Headset Gamer Pro', 'Headset confortável com áudio imersivo para jogos e chamadas.', 349.90, 14, TRUE, 'Acessórios', 'https://images.unsplash.com/photo-1599669454699-248893623440?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD002');
INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD003', 'Mouse sem fio Precision', 'Mouse sem fio ergonômico para trabalho e uso diário.', 129.90, 24, TRUE, 'Acessórios', 'https://images.unsplash.com/photo-1527814050087-3793815479db?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD003');
INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD004', 'Monitor 24 Full HD', 'Monitor de 24 polegadas com imagem nítida para produtividade.', 899.90, 6, TRUE, 'Monitores', 'https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD004');
INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD005', 'Teclado Mecânico RGB', 'Teclado mecânico com iluminação RGB e resposta precisa.', 279.90, 11, TRUE, 'Acessórios', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD005');
INSERT INTO produtos (codigo, nome, descricao, preco, quantidade_estoque, ativo, categoria, imagem_url)
SELECT 'PROD006', 'Webcam Full HD', 'Webcam Full HD para reuniões, aulas e transmissões.', 219.90, 16, TRUE, 'Periféricos', 'https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=900'
WHERE NOT EXISTS (SELECT 1 FROM produtos WHERE codigo = 'PROD006');
INSERT INTO clientes (documento, nome, email, telefone, endereco, ativo)
SELECT '52998224725', 'Cliente Demonstração', 'cliente@payloadexpress.com', '16999990000', 'Rua das Tecnologias, 100, Centro, São Carlos - SP', TRUE
WHERE NOT EXISTS (SELECT 1 FROM clientes WHERE documento = '52998224725');

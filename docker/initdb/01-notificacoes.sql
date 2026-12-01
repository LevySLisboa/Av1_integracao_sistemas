-- Cada serviço tem o seu banco. O banco "provas" é criado pelo POSTGRES_DB; este cria o do serviço de notificações.
-- (Roda só na primeira subida do volume. Para refazer: docker compose down -v)
CREATE DATABASE notificacoes;

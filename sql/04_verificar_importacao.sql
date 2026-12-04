-- Execute conectado ao banco mtg_manager no Azure SQL.
SELECT 'Jogadores' AS tabela, COUNT_BIG(*) AS total FROM dbo.jogador
UNION ALL SELECT 'Formatos', COUNT_BIG(*) FROM dbo.formato
UNION ALL SELECT 'Cartas', COUNT_BIG(*) FROM dbo.carta
UNION ALL SELECT 'Impressoes', COUNT_BIG(*) FROM dbo.carta_impressao
UNION ALL SELECT 'Legalidades', COUNT_BIG(*) FROM dbo.carta_legalidade
UNION ALL SELECT 'Faces', COUNT_BIG(*) FROM dbo.carta_face
UNION ALL SELECT 'Decks', COUNT_BIG(*) FROM dbo.deck
UNION ALL SELECT 'Torneios', COUNT_BIG(*) FROM dbo.torneio;
GO

-- Impressões sem carta canônica associada (algumas podem não ter oracle_id).
SELECT COUNT_BIG(*) AS impressoes_sem_carta
FROM dbo.carta_impressao
WHERE carta_id IS NULL;
GO

-- Cartas sem identidade de cores (incolor ou sem identidade definida).
SELECT COUNT_BIG(*) AS cartas_sem_identidade_cor
FROM dbo.carta
WHERE identidade_cor = N'';
GO

/*
    MTG Manager - Corrige a precisao do valor_mana para importar cartas
    com valores de mana extraordinariamente altos (ex.: Gleemax, CMC 1.000.000).

    Execute conectado diretamente ao banco mtg_manager no Azure SQL.
*/

ALTER TABLE dbo.carta
ALTER COLUMN valor_mana DECIMAL(12,3) NULL;
GO

-- Conferencia da precisao e escala apos a alteracao.
SELECT
    c.name AS coluna,
    t.name AS tipo,
    c.precision AS precisao,
    c.scale AS escala
FROM sys.columns c
INNER JOIN sys.types t ON t.user_type_id = c.user_type_id
WHERE c.object_id = OBJECT_ID(N'dbo.carta')
  AND c.name = N'valor_mana';
GO

/*
    MTG Manager - Migracao para Azure SQL Database / Scryfall
    Conecte-se diretamente ao banco mtg_manager antes de executar.
    Execute depois de mtg_manager_azure_schema.sql e antes do importador.
    Preserva jogadores, decks e torneios.
*/


/* 1. A carta passa a ser identificada por oracle_id, nao pelo nome.
      Existem nomes repetidos associados a Oracle IDs diferentes. */
IF EXISTS (
    SELECT 1
    FROM sys.key_constraints
    WHERE name = N'UQ_carta_nome_ingles'
      AND parent_object_id = OBJECT_ID(N'dbo.carta')
)
BEGIN
    ALTER TABLE dbo.carta DROP CONSTRAINT UQ_carta_nome_ingles;
END;
GO

/* Aumenta os tamanhos para comportar nomes e linhas de tipo do Scryfall. */
ALTER TABLE dbo.carta ALTER COLUMN nome_ingles NVARCHAR(250) NOT NULL;
ALTER TABLE dbo.carta ALTER COLUMN nome_localizado NVARCHAR(250) NULL;
ALTER TABLE dbo.carta ALTER COLUMN tipo_carta NVARCHAR(300) NOT NULL;
GO

/* 2. Novas propriedades canonicas da carta (Oracle card). */
IF COL_LENGTH(N'dbo.carta', N'oracle_id') IS NULL
    ALTER TABLE dbo.carta ADD oracle_id UNIQUEIDENTIFIER NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'custo_mana') IS NULL
    ALTER TABLE dbo.carta ADD custo_mana NVARCHAR(120) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'valor_mana') IS NULL
    ALTER TABLE dbo.carta ADD valor_mana DECIMAL(8,3) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'texto_regras') IS NULL
    ALTER TABLE dbo.carta ADD texto_regras NVARCHAR(MAX) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'poder') IS NULL
    ALTER TABLE dbo.carta ADD poder NVARCHAR(20) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'resistencia') IS NULL
    ALTER TABLE dbo.carta ADD resistencia NVARCHAR(20) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'cores') IS NULL
    ALTER TABLE dbo.carta ADD cores NVARCHAR(5) NOT NULL
        CONSTRAINT DF_carta_cores DEFAULT (N'');
GO

IF COL_LENGTH(N'dbo.carta', N'palavras_chave') IS NULL
    ALTER TABLE dbo.carta ADD palavras_chave NVARCHAR(1000) NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'edhrec_rank') IS NULL
    ALTER TABLE dbo.carta ADD edhrec_rank INT NULL;
GO

IF COL_LENGTH(N'dbo.carta', N'game_changer') IS NULL
    ALTER TABLE dbo.carta ADD game_changer BIT NOT NULL
        CONSTRAINT DF_carta_game_changer DEFAULT (0);
GO

IF COL_LENGTH(N'dbo.carta', N'idioma_origem') IS NULL
    ALTER TABLE dbo.carta ADD idioma_origem NVARCHAR(10) NULL;
GO

/* Oracle ID e a chave natural da carta. Nomes nao sao unicos no dataset. */
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'UX_carta_oracle_id'
      AND object_id = OBJECT_ID(N'dbo.carta')
)
BEGIN
    CREATE UNIQUE INDEX UX_carta_oracle_id
        ON dbo.carta(oracle_id)
        WHERE oracle_id IS NOT NULL;
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_carta_nome_ingles'
      AND object_id = OBJECT_ID(N'dbo.carta')
)
    CREATE NONCLUSTERED INDEX IX_carta_nome_ingles
        ON dbo.carta(nome_ingles);
GO

/* 3. Cada impressao/edicao de uma carta e um registro separado. */
IF OBJECT_ID(N'dbo.carta_impressao', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.carta_impressao (
        scryfall_id UNIQUEIDENTIFIER NOT NULL
            CONSTRAINT PK_carta_impressao PRIMARY KEY,
        carta_id BIGINT NULL,
        nome_scryfall NVARCHAR(350) NOT NULL,
        codigo_edicao NVARCHAR(12) NULL,
        nome_edicao NVARCHAR(160) NULL,
        tipo_edicao NVARCHAR(40) NULL,
        numero_coletor NVARCHAR(30) NULL,
        raridade NVARCHAR(20) NULL,
        idioma NVARCHAR(10) NULL,
        nome_impresso NVARCHAR(250) NULL,
        tipo_impresso NVARCHAR(300) NULL,
        texto_impresso NVARCHAR(MAX) NULL,
        data_lancamento DATE NULL,
        imagem_normal NVARCHAR(1000) NULL,
        imagem_grande NVARCHAR(1000) NULL,
        preco_usd DECIMAL(12,2) NULL,
        foil BIT NOT NULL CONSTRAINT DF_carta_impressao_foil DEFAULT (0),
        nonfoil BIT NOT NULL CONSTRAINT DF_carta_impressao_nonfoil DEFAULT (0),
        promocional BIT NOT NULL CONSTRAINT DF_carta_impressao_promocional DEFAULT (0),
        layout NVARCHAR(30) NULL,
        CONSTRAINT FK_carta_impressao_carta
            FOREIGN KEY (carta_id) REFERENCES dbo.carta(id) ON DELETE SET NULL
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_carta_impressao_carta'
      AND object_id = OBJECT_ID(N'dbo.carta_impressao')
)
    CREATE NONCLUSTERED INDEX IX_carta_impressao_carta
        ON dbo.carta_impressao(carta_id);
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_carta_impressao_edicao'
      AND object_id = OBJECT_ID(N'dbo.carta_impressao')
)
    CREATE NONCLUSTERED INDEX IX_carta_impressao_edicao
        ON dbo.carta_impressao(codigo_edicao, numero_coletor);
GO

/* 4. Legalidade por formato. Ex.: commander = legal / banned / not_legal. */
IF OBJECT_ID(N'dbo.carta_legalidade', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.carta_legalidade (
        carta_id BIGINT NOT NULL,
        formato_codigo NVARCHAR(30) NOT NULL,
        status NVARCHAR(20) NOT NULL,
        CONSTRAINT PK_carta_legalidade PRIMARY KEY (carta_id, formato_codigo),
        CONSTRAINT FK_carta_legalidade_carta
            FOREIGN KEY (carta_id) REFERENCES dbo.carta(id) ON DELETE CASCADE,
        CONSTRAINT CK_carta_legalidade_status
            CHECK (status IN (N'legal', N'not_legal', N'banned', N'restricted'))
    );
END;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = N'IX_carta_legalidade_formato_status'
      AND object_id = OBJECT_ID(N'dbo.carta_legalidade')
)
    CREATE NONCLUSTERED INDEX IX_carta_legalidade_formato_status
        ON dbo.carta_legalidade(formato_codigo, status);
GO

/* 5. Faces de cartas dupla-face, aventura, split etc. */
IF OBJECT_ID(N'dbo.carta_face', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.carta_face (
        id BIGINT IDENTITY(1,1) NOT NULL
            CONSTRAINT PK_carta_face PRIMARY KEY,
        carta_id BIGINT NOT NULL,
        ordem SMALLINT NOT NULL,
        nome NVARCHAR(250) NULL,
        custo_mana NVARCHAR(120) NULL,
        tipo_carta NVARCHAR(300) NULL,
        texto_regras NVARCHAR(MAX) NULL,
        poder NVARCHAR(20) NULL,
        resistencia NVARCHAR(20) NULL,
        imagem_normal NVARCHAR(1000) NULL,
        CONSTRAINT FK_carta_face_carta
            FOREIGN KEY (carta_id) REFERENCES dbo.carta(id) ON DELETE CASCADE,
        CONSTRAINT UQ_carta_face_ordem UNIQUE (carta_id, ordem)
    );
END;
GO

/* Conferencia da estrutura criada. */
SELECT
    COL_LENGTH(N'dbo.carta', N'oracle_id') AS oracle_id,
    OBJECT_ID(N'dbo.carta_impressao', N'U') AS tabela_carta_impressao,
    OBJECT_ID(N'dbo.carta_legalidade', N'U') AS tabela_carta_legalidade,
    OBJECT_ID(N'dbo.carta_face', N'U') AS tabela_carta_face;
GO

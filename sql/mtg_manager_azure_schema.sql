/*
    MTG Manager - Azure SQL Database
    Abra uma conexao diretamente no banco mtg_manager e execute este script.
    Cria as tabelas principais e os dados demonstrativos.
    Nao executa CREATE DATABASE nem USE, pois o banco ja foi criado no Azure.
*/


/* Tabelas principais */
CREATE TABLE dbo.jogador (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_jogador PRIMARY KEY,
    nome NVARCHAR(100) NOT NULL,
    email NVARCHAR(150) NOT NULL CONSTRAINT UQ_jogador_email UNIQUE,
    data_cadastro DATETIME2(0) NOT NULL CONSTRAINT DF_jogador_data_cadastro DEFAULT (SYSDATETIME())
);
GO

CREATE TABLE dbo.formato (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_formato PRIMARY KEY,
    nome NVARCHAR(60) NOT NULL CONSTRAINT UQ_formato_nome UNIQUE,
    tamanho_minimo SMALLINT NOT NULL,
    tamanho_maximo SMALLINT NOT NULL,
    limite_copias SMALLINT NOT NULL CONSTRAINT DF_formato_limite_copias DEFAULT (1),
    exige_comandante BIT NOT NULL CONSTRAINT DF_formato_exige_comandante DEFAULT (0),
    ativo BIT NOT NULL CONSTRAINT DF_formato_ativo DEFAULT (1),
    CONSTRAINT CK_formato_tamanho CHECK (tamanho_minimo > 0 AND tamanho_maximo >= tamanho_minimo),
    CONSTRAINT CK_formato_limite CHECK (limite_copias > 0)
);
GO

CREATE TABLE dbo.carta (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_carta PRIMARY KEY,
    nome_ingles NVARCHAR(150) NOT NULL CONSTRAINT UQ_carta_nome_ingles UNIQUE,
    nome_localizado NVARCHAR(150) NULL,
    tipo_carta NVARCHAR(150) NOT NULL,
    identidade_cor NVARCHAR(5) NOT NULL CONSTRAINT DF_carta_identidade_cor DEFAULT (N''),
    terreno_basico BIT NOT NULL CONSTRAINT DF_carta_terreno_basico DEFAULT (0),
    pode_ser_comandante BIT NOT NULL CONSTRAINT DF_carta_pode_ser_comandante DEFAULT (0),
    limite_copias SMALLINT NOT NULL CONSTRAINT DF_carta_limite_copias DEFAULT (1),
    CONSTRAINT CK_carta_limite CHECK (limite_copias > 0)
);
GO

CREATE TABLE dbo.carta_banida (
    formato_id BIGINT NOT NULL,
    carta_id BIGINT NOT NULL,
    motivo NVARCHAR(500) NULL,
    CONSTRAINT PK_carta_banida PRIMARY KEY (formato_id, carta_id),
    CONSTRAINT FK_carta_banida_formato FOREIGN KEY (formato_id) REFERENCES dbo.formato(id),
    CONSTRAINT FK_carta_banida_carta FOREIGN KEY (carta_id) REFERENCES dbo.carta(id)
);
GO

/* Decks e cartas que compoem cada deck */
CREATE TABLE dbo.deck (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_deck PRIMARY KEY,
    jogador_id BIGINT NOT NULL,
    formato_id BIGINT NOT NULL,
    comandante_id BIGINT NULL,
    nome NVARCHAR(100) NOT NULL,
    data_criacao DATETIME2(0) NOT NULL CONSTRAINT DF_deck_data_criacao DEFAULT (SYSDATETIME()),
    ativo BIT NOT NULL CONSTRAINT DF_deck_ativo DEFAULT (1),
    CONSTRAINT FK_deck_jogador FOREIGN KEY (jogador_id) REFERENCES dbo.jogador(id),
    CONSTRAINT FK_deck_formato FOREIGN KEY (formato_id) REFERENCES dbo.formato(id),
    CONSTRAINT FK_deck_comandante FOREIGN KEY (comandante_id) REFERENCES dbo.carta(id)
);
GO

-- O comandante fica em deck.comandante_id; esta tabela guarda as cartas do deck principal.
CREATE TABLE dbo.deck_carta (
    deck_id BIGINT NOT NULL,
    carta_id BIGINT NOT NULL,
    quantidade SMALLINT NOT NULL CONSTRAINT DF_deck_carta_quantidade DEFAULT (1),
    CONSTRAINT PK_deck_carta PRIMARY KEY (deck_id, carta_id),
    CONSTRAINT CK_deck_carta_quantidade CHECK (quantidade > 0),
    CONSTRAINT FK_deck_carta_deck FOREIGN KEY (deck_id) REFERENCES dbo.deck(id) ON DELETE CASCADE,
    CONSTRAINT FK_deck_carta_carta FOREIGN KEY (carta_id) REFERENCES dbo.carta(id)
);
GO

/* Histórico das validações */
CREATE TABLE dbo.validacao_deck (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_validacao_deck PRIMARY KEY,
    deck_id BIGINT NOT NULL,
    data_validacao DATETIME2(0) NOT NULL CONSTRAINT DF_validacao_deck_data DEFAULT (SYSDATETIME()),
    aprovado BIT NOT NULL,
    total_cartas SMALLINT NOT NULL,
    resumo NVARCHAR(500) NULL,
    CONSTRAINT FK_validacao_deck_deck FOREIGN KEY (deck_id) REFERENCES dbo.deck(id) ON DELETE CASCADE
);
GO

CREATE TABLE dbo.erro_validacao (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_erro_validacao PRIMARY KEY,
    validacao_id BIGINT NOT NULL,
    carta_id BIGINT NULL,
    regra NVARCHAR(80) NOT NULL,
    descricao NVARCHAR(500) NOT NULL,
    CONSTRAINT FK_erro_validacao_validacao FOREIGN KEY (validacao_id) REFERENCES dbo.validacao_deck(id) ON DELETE CASCADE,
    CONSTRAINT FK_erro_validacao_carta FOREIGN KEY (carta_id) REFERENCES dbo.carta(id)
);
GO

/* Torneios, inscricoes e partidas */
CREATE TABLE dbo.torneio (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_torneio PRIMARY KEY,
    formato_id BIGINT NOT NULL,
    nome NVARCHAR(120) NOT NULL,
    data_inicio DATE NOT NULL,
    data_fim DATE NULL,
    status NVARCHAR(20) NOT NULL CONSTRAINT DF_torneio_status DEFAULT (N'PLANEJADO'),
    CONSTRAINT FK_torneio_formato FOREIGN KEY (formato_id) REFERENCES dbo.formato(id),
    CONSTRAINT CK_torneio_status CHECK (status IN (N'PLANEJADO', N'EM_ANDAMENTO', N'ENCERRADO', N'CANCELADO')),
    CONSTRAINT CK_torneio_datas CHECK (data_fim IS NULL OR data_fim >= data_inicio)
);
GO

CREATE TABLE dbo.inscricao (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_inscricao PRIMARY KEY,
    torneio_id BIGINT NOT NULL,
    jogador_id BIGINT NOT NULL,
    deck_id BIGINT NOT NULL,
    data_inscricao DATETIME2(0) NOT NULL CONSTRAINT DF_inscricao_data DEFAULT (SYSDATETIME()),
    status NVARCHAR(20) NOT NULL CONSTRAINT DF_inscricao_status DEFAULT (N'CONFIRMADA'),
    CONSTRAINT UQ_inscricao_jogador UNIQUE (torneio_id, jogador_id),
    CONSTRAINT FK_inscricao_torneio FOREIGN KEY (torneio_id) REFERENCES dbo.torneio(id) ON DELETE CASCADE,
    CONSTRAINT FK_inscricao_jogador FOREIGN KEY (jogador_id) REFERENCES dbo.jogador(id),
    CONSTRAINT FK_inscricao_deck FOREIGN KEY (deck_id) REFERENCES dbo.deck(id),
    CONSTRAINT CK_inscricao_status CHECK (status IN (N'CONFIRMADA', N'CANCELADA'))
);
GO

CREATE TABLE dbo.rodada (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_rodada PRIMARY KEY,
    torneio_id BIGINT NOT NULL,
    numero SMALLINT NOT NULL,
    CONSTRAINT UQ_rodada_numero UNIQUE (torneio_id, numero),
    CONSTRAINT FK_rodada_torneio FOREIGN KEY (torneio_id) REFERENCES dbo.torneio(id) ON DELETE CASCADE
);
GO

CREATE TABLE dbo.partida (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_partida PRIMARY KEY,
    rodada_id BIGINT NOT NULL,
    mesa SMALLINT NOT NULL CONSTRAINT DF_partida_mesa DEFAULT (1),
    data_hora DATETIME2(0) NULL,
    CONSTRAINT FK_partida_rodada FOREIGN KEY (rodada_id) REFERENCES dbo.rodada(id) ON DELETE CASCADE
);
GO

CREATE TABLE dbo.partida_participante (
    partida_id BIGINT NOT NULL,
    inscricao_id BIGINT NOT NULL,
    colocacao SMALLINT NULL,
    pontos DECIMAL(5,2) NOT NULL CONSTRAINT DF_partida_participante_pontos DEFAULT (0),
    venceu BIT NOT NULL CONSTRAINT DF_partida_participante_venceu DEFAULT (0),
    CONSTRAINT PK_partida_participante PRIMARY KEY (partida_id, inscricao_id),
    CONSTRAINT FK_pp_partida FOREIGN KEY (partida_id) REFERENCES dbo.partida(id) ON DELETE CASCADE,
    CONSTRAINT FK_pp_inscricao FOREIGN KEY (inscricao_id) REFERENCES dbo.inscricao(id)
);
GO

/* Dados demonstrativos para iniciar os testes */
IF NOT EXISTS (SELECT 1 FROM dbo.formato WHERE nome = N'Commander')
BEGIN
    INSERT INTO dbo.formato (nome, tamanho_minimo, tamanho_maximo, limite_copias, exige_comandante)
    VALUES (N'Commander', 100, 100, 1, 1);
END;

IF NOT EXISTS (SELECT 1 FROM dbo.jogador WHERE email = N'teste@mtg.local')
BEGIN
    INSERT INTO dbo.jogador (nome, email)
    VALUES (N'Jogador de Teste', N'teste@mtg.local');
END;

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Vren, the Relentless')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Vren, the Relentless', N'Vren, o Implacavel', N'Legendary Creature - Rat Wizard', N'UB', 0, 1, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Sol Ring')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Sol Ring', N'Anel Solar', N'Artifact', N'', 0, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Arcane Signet')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Arcane Signet', N'Sinete Arcano', N'Artifact', N'', 0, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Counterspell')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Counterspell', N'Contramagica', N'Instant', N'U', 0, 0, 1);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Island')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Island', N'Ilha', N'Basic Land - Island', N'U', 1, 0, 99);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Swamp')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Swamp', N'Pantano', N'Basic Land - Swamp', N'B', 1, 0, 99);

IF NOT EXISTS (SELECT 1 FROM dbo.carta WHERE nome_ingles = N'Mana Crypt')
    INSERT INTO dbo.carta (nome_ingles, nome_localizado, tipo_carta, identidade_cor, terreno_basico, pode_ser_comandante, limite_copias)
    VALUES (N'Mana Crypt', N'Cripta de Mana', N'Artifact', N'', 0, 0, 1);

-- Exemplo demonstrativo de carta banida. A lista completa deve ser cadastrada e mantida atualizada.
IF NOT EXISTS (
    SELECT 1
    FROM dbo.carta_banida cb
    INNER JOIN dbo.formato f ON f.id = cb.formato_id
    INNER JOIN dbo.carta c ON c.id = cb.carta_id
    WHERE f.nome = N'Commander' AND c.nome_ingles = N'Mana Crypt'
)
BEGIN
    INSERT INTO dbo.carta_banida (formato_id, carta_id, motivo)
    SELECT f.id, c.id, N'Registro demonstrativo de carta banida no formato Commander.'
    FROM dbo.formato f
    CROSS JOIN dbo.carta c
    WHERE f.nome = N'Commander' AND c.nome_ingles = N'Mana Crypt';
END;
GO

/* Conferencia rapida da carga inicial */
SELECT id, nome, email, data_cadastro FROM dbo.jogador;
SELECT id, nome, tamanho_minimo, tamanho_maximo, exige_comandante FROM dbo.formato;
SELECT id, nome_ingles, identidade_cor, tipo_carta FROM dbo.carta ORDER BY nome_ingles;
GO

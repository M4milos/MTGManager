package br.com.mtgmanager.importacao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ScryfallCartaDTO {
    String oracleId;
    String nome;
    String tipoCarta;
    String custoMana;
    BigDecimal valorMana;
    String textoRegras;
    String poder;
    String resistencia;
    String cores;
    String identidadeCor;
    String palavrasChave;
    String idiomaOrigem;
    Integer edhrecRank;
    boolean terrenoBasico;
    boolean podeSerComandante;
    int limiteCopias;
    boolean gameChanger;
    Map<String, String> legalidades = new LinkedHashMap<>();
    List<ScryfallFaceDTO> faces = new ArrayList<>();
}

final class ScryfallFaceDTO {
    int ordem;
    String nome;
    String custoMana;
    String tipoCarta;
    String textoRegras;
    String poder;
    String resistencia;
    String imagemNormal;
}

final class ScryfallImpressaoDTO {
    String scryfallId;
    String nome;
    String codigoEdicao;
    String nomeEdicao;
    String tipoEdicao;
    String numeroColetor;
    String raridade;
    String idioma;
    String nomeImpresso;
    String tipoImpresso;
    String textoImpresso;
    java.sql.Date dataLancamento;
    String imagemNormal;
    String imagemGrande;
    BigDecimal precoUsd;
    boolean foil;
    boolean nonfoil;
    boolean promocional;
    String layout;
}

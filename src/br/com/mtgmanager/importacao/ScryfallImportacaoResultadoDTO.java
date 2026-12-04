package br.com.mtgmanager.importacao;

/** Resumo da importacao da base Scryfall. */
public class ScryfallImportacaoResultadoDTO {
    private long registrosLidos;
    private long cartasCanonicas;
    private long impressoes;
    private long registrosSemOracleId;
    private long faces;
    private long legalidades;

    void adicionarRegistroLido() { registrosLidos++; }
    void adicionarCartaCanonica() { cartasCanonicas++; }
    void adicionarImpressao() { impressoes++; }
    void adicionarSemOracleId() { registrosSemOracleId++; }
    void adicionarFaces(long quantidade) { faces += quantidade; }
    void adicionarLegalidades(long quantidade) { legalidades += quantidade; }

    public long getRegistrosLidos() { return registrosLidos; }
    public long getCartasCanonicas() { return cartasCanonicas; }
    public long getImpressoes() { return impressoes; }
    public long getRegistrosSemOracleId() { return registrosSemOracleId; }
    public long getFaces() { return faces; }
    public long getLegalidades() { return legalidades; }
}

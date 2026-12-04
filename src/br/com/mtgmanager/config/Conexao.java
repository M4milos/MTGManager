package br.com.mtgmanager.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Centraliza a abertura de conexoes JDBC com o Azure SQL Database.
 *
 * Configure MTG_DB_URL, MTG_DB_USER e MTG_DB_PASSWORD nas variaveis
 * de ambiente da configuracao de execucao do Eclipse.
 */
public final class Conexao {
    private static final String URL_PADRAO =
            "jdbc:sqlserver://sql-mtg-manager.database.windows.net:1433;"
            + "databaseName=mtg_manager;"
            + "encrypt=true;"
            + "trustServerCertificate=false;"
            + "hostNameInCertificate=*.database.windows.net;"
            + "loginTimeout=30";

    private Conexao() {
    }

    public static Connection obterConexao() throws SQLException {
        String url = valorOuPadrao("MTG_DB_URL", URL_PADRAO);
        String usuario = valorOuPadrao("MTG_DB_USER", "MTG");
        String senha = System.getenv("MTG_DB_PASSWORD");

        if (senha == null || senha.isBlank()) {
            throw new SQLException(
                    "Defina a variavel de ambiente MTG_DB_PASSWORD na configuracao de execucao do Eclipse.");
        }

        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                    "Driver JDBC do SQL Server nao encontrado. Adicione o arquivo mssql-jdbc (JRE 11+) ao Build Path.", e);
        }

        return DriverManager.getConnection(url, usuario, senha);
    }

    private static String valorOuPadrao(String variavel, String valorPadrao) {
        String valor = System.getenv(variavel);
        return valor == null || valor.isBlank() ? valorPadrao : valor.trim();
    }
}

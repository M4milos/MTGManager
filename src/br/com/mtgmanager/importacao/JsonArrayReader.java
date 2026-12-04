package br.com.mtgmanager.importacao;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Le um array JSON grande de forma incremental.
 * Mantem em memoria somente o objeto atual, evitando carregar os 658 MB de uma vez.
 * Implementacao limitada aos tipos padrao do JSON: objeto, array, string, numero,
 * boolean e null.
 */
final class JsonArrayReader implements Closeable {
    private final Reader reader;
    private int lookahead = Integer.MIN_VALUE;
    private boolean iniciado;
    private boolean finalizado;
    private boolean primeiro = true;

    JsonArrayReader(Reader reader) {
        this.reader = reader instanceof BufferedReader ? reader : new BufferedReader(reader, 1024 * 1024);
    }

    @SuppressWarnings("unchecked")
    Map<String, Object> proximoObjeto() throws IOException {
        if (finalizado) return null;

        if (!iniciado) {
            pularEspacos();
            esperar('[');
            iniciado = true;
        }

        pularEspacos();

        if (espiar() == ']') {
            consumir();
            finalizado = true;
            return null;
        }

        if (!primeiro) {
            esperar(',');
            pularEspacos();
        }
        primeiro = false;

        Object valor = lerValor();
        if (!(valor instanceof Map)) {
            throw erro("Era esperado um objeto dentro do array principal.");
        }
        return (Map<String, Object>) valor;
    }

    private Object lerValor() throws IOException {
        pularEspacos();
        int c = espiar();

        switch (c) {
            case '{': return lerObjeto();
            case '[': return lerArray();
            case '"': return lerString();
            case 't':
                lerLiteral("true");
                return Boolean.TRUE;
            case 'f':
                lerLiteral("false");
                return Boolean.FALSE;
            case 'n':
                lerLiteral("null");
                return null;
            default:
                if (c == '-' || (c >= '0' && c <= '9')) return lerNumero();
                throw erro("Valor JSON inesperado.");
        }
    }

    private Map<String, Object> lerObjeto() throws IOException {
        esperar('{');
        Map<String, Object> objeto = new LinkedHashMap<>();
        pularEspacos();

        if (espiar() == '}') {
            consumir();
            return objeto;
        }

        while (true) {
            pularEspacos();
            if (espiar() != '"') throw erro("Chave de objeto JSON invalida.");

            String chave = lerString();
            pularEspacos();
            esperar(':');
            Object valor = lerValor();
            objeto.put(chave, valor);

            pularEspacos();
            int separador = consumir();
            if (separador == '}') return objeto;
            if (separador != ',') throw erro("Esperado ',' ou '}' no objeto JSON.");
        }
    }

    private List<Object> lerArray() throws IOException {
        esperar('[');
        List<Object> lista = new ArrayList<>();
        pularEspacos();

        if (espiar() == ']') {
            consumir();
            return lista;
        }

        while (true) {
            lista.add(lerValor());
            pularEspacos();
            int separador = consumir();
            if (separador == ']') return lista;
            if (separador != ',') throw erro("Esperado ',' ou ']' no array JSON.");
        }
    }

    private String lerString() throws IOException {
        esperar('"');
        StringBuilder valor = new StringBuilder();

        while (true) {
            int c = consumir();
            if (c == -1) throw erro("Fim inesperado dentro de uma string JSON.");
            if (c == '"') return valor.toString();

            if (c == '\\') {
                int escape = consumir();
                switch (escape) {
                    case '"': valor.append('"'); break;
                    case '\\': valor.append('\\'); break;
                    case '/': valor.append('/'); break;
                    case 'b': valor.append('\b'); break;
                    case 'f': valor.append('\f'); break;
                    case 'n': valor.append('\n'); break;
                    case 'r': valor.append('\r'); break;
                    case 't': valor.append('\t'); break;
                    case 'u':
                        int codigo = 0;
                        for (int i = 0; i < 4; i++) {
                            int hex = Character.digit(consumir(), 16);
                            if (hex < 0) throw erro("Escape Unicode invalido.");
                            codigo = (codigo << 4) + hex;
                        }
                        valor.append((char) codigo);
                        break;
                    default: throw erro("Sequencia de escape invalida.");
                }
            } else {
                if (c < 0x20) throw erro("Caractere de controle invalido em string JSON.");
                valor.append((char) c);
            }
        }
    }

    private BigDecimal lerNumero() throws IOException {
        StringBuilder numero = new StringBuilder();
        while (true) {
            int c = espiar();
            if (c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E' ||
                    (c >= '0' && c <= '9')) {
                numero.append((char) consumir());
            } else {
                break;
            }
        }

        try {
            return new BigDecimal(numero.toString());
        } catch (NumberFormatException ex) {
            throw erro("Numero JSON invalido: " + numero);
        }
    }

    private void lerLiteral(String literal) throws IOException {
        for (int i = 0; i < literal.length(); i++) {
            if (consumir() != literal.charAt(i)) {
                throw erro("Literal JSON invalido.");
            }
        }
    }

    private void pularEspacos() throws IOException {
        while (true) {
            int c = espiar();
            if (c == 0xFEFF || c == ' ' || c == '\n' || c == '\r' || c == '\t') {
                consumir();
            } else {
                return;
            }
        }
    }

    private void esperar(char esperado) throws IOException {
        int atual = consumir();
        if (atual != esperado) {
            throw erro("Esperado '" + esperado + "', recebido '" + (char) atual + "'.");
        }
    }

    private int espiar() throws IOException {
        if (lookahead == Integer.MIN_VALUE) lookahead = reader.read();
        return lookahead;
    }

    private int consumir() throws IOException {
        int atual = espiar();
        lookahead = Integer.MIN_VALUE;
        return atual;
    }

    private IOException erro(String mensagem) {
        return new IOException(mensagem);
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}

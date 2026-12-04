package br.com.mtgmanager.app;

import br.com.mtgmanager.view.MainFrame;

/** Ponto de entrada unico da aplicacao MTG Manager. */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        // MainFrame configura o tema e inicia a interface na EDT.
        MainFrame.main(args);
    }
}

package br.com.mtgmanager.dao;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dto.IndicadoresDTO;
import br.com.mtgmanager.dto.RelatorioItemDTO;
import br.com.mtgmanager.dto.RelatorioJogadorDTO;

public interface RelatorioDAO {
    IndicadoresDTO indicadores() throws SQLException;
    List<RelatorioJogadorDTO> rankingJogadores() throws SQLException;
    List<RelatorioItemDTO> comandantesPopulares() throws SQLException;
    List<RelatorioItemDTO> validacoes() throws SQLException;
}

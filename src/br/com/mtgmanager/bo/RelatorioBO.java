package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.util.List;
import br.com.mtgmanager.dao.RelatorioDAO;
import br.com.mtgmanager.dto.IndicadoresDTO;
import br.com.mtgmanager.dto.RelatorioItemDTO;
import br.com.mtgmanager.dto.RelatorioJogadorDTO;

public class RelatorioBO {
    private final RelatorioDAO dao;
    public RelatorioBO(RelatorioDAO dao){this.dao=dao;}
    public IndicadoresDTO indicadores()throws SQLException{return dao.indicadores();}
    public List<RelatorioJogadorDTO> rankingJogadores()throws SQLException{return dao.rankingJogadores();}
    public List<RelatorioItemDTO> comandantesPopulares()throws SQLException{return dao.comandantesPopulares();}
    public List<RelatorioItemDTO> validacoes()throws SQLException{return dao.validacoes();}
}

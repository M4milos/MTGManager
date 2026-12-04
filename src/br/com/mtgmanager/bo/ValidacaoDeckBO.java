package br.com.mtgmanager.bo;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import br.com.mtgmanager.dao.ValidacaoDeckDAO;
import br.com.mtgmanager.dto.DeckValidacaoDTO;
import br.com.mtgmanager.dto.ErroValidacaoDTO;
import br.com.mtgmanager.dto.ItemDeckValidacaoDTO;
import br.com.mtgmanager.dto.ValidacaoResultadoDTO;

public class ValidacaoDeckBO {
    private final ValidacaoDeckDAO dao;
    public ValidacaoDeckBO(ValidacaoDeckDAO dao){this.dao=dao;}

    public ValidacaoResultadoDTO validar(long deckId)throws SQLException{
        DeckValidacaoDTO deck=dao.buscarDeck(deckId);
        String formatoCodigo=normalizarFormato(deck.getFormatoNome());
        List<ItemDeckValidacaoDTO> itens=dao.buscarItens(deckId,formatoCodigo);
        List<ErroValidacaoDTO> erros=new ArrayList<>();
        int total=itens.stream().mapToInt(ItemDeckValidacaoDTO::getQuantidade).sum()+(deck.getComandanteId()!=null?1:0);
        if(total<deck.getTamanhoMinimo()||total>deck.getTamanhoMaximo())
            erro(erros,null,"TAMANHO","O deck possui "+total+" cartas; o formato exige entre "+deck.getTamanhoMinimo()+" e "+deck.getTamanhoMaximo()+".");
        if(deck.isExigeComandante()&&deck.getComandanteId()==null)
            erro(erros,null,"COMANDANTE_AUSENTE","Este formato exige a seleção de um comandante.");
        if(deck.getComandanteId()!=null){
            if(!deck.isComandantePodeSer())erro(erros,deck.getComandanteId(),"COMANDANTE_INVALIDO","A carta selecionada não está marcada como elegível para comandante.");
            String legal=dao.buscarLegalidade(deck.getComandanteId(),formatoCodigo);
            if("banned".equalsIgnoreCase(legal)||"not_legal".equalsIgnoreCase(legal)||dao.estaBanida(deck.getFormatoId(),deck.getComandanteId()))
                erro(erros,deck.getComandanteId(),"COMANDANTE_ILEGAL","O comandante não é permitido neste formato.");
        }
        Set<Character> identidadeComandante=cores(deck.getComandanteIdentidade());
        for(ItemDeckValidacaoDTO item:itens){
            if(item.isBanida()||"banned".equalsIgnoreCase(item.getLegalidade())||"not_legal".equalsIgnoreCase(item.getLegalidade()))
                erro(erros,item.getCartaId(),"CARTA_ILEGAL",item.getNome()+" não é permitida no formato "+deck.getFormatoNome()+".");
            int limite=item.getLimiteCopias()>0?item.getLimiteCopias():deck.getLimiteCopias();
            if(!item.isTerrenoBasico()&&item.getQuantidade()>limite)
                erro(erros,item.getCartaId(),"LIMITE_COPIAS",item.getNome()+" possui "+item.getQuantidade()+" cópias; o limite é "+limite+".");
            if(deck.isExigeComandante()&&deck.getComandanteId()!=null){
                Set<Character> identidadeCarta=cores(item.getIdentidadeCor());
                if(!identidadeComandante.containsAll(identidadeCarta))
                    erro(erros,item.getCartaId(),"IDENTIDADE_COR","A identidade de cores de "+item.getNome()+" não é compatível com o comandante.");
            }
        }
        ValidacaoResultadoDTO resultado=new ValidacaoResultadoDTO();resultado.setDeckId(deckId);resultado.setDeckNome(deck.getNome());resultado.setTotalCartas(total);resultado.setAprovado(erros.isEmpty());
        resultado.setResumo(erros.isEmpty()?"Deck aprovado nas regras cadastradas para "+deck.getFormatoNome()+".":erros.size()+" problema(s) encontrado(s) na validação.");resultado.getErros().addAll(erros);
        resultado.setId(dao.salvarResultado(deckId,resultado.isAprovado(),total,resultado.getResumo(),erros));
        return resultado;
    }
    private static void erro(List<ErroValidacaoDTO> lista,Long cartaId,String regra,String descricao){ErroValidacaoDTO e=new ErroValidacaoDTO();e.setCartaId(cartaId);e.setRegra(regra);e.setDescricao(descricao);lista.add(e);}
    private static Set<Character> cores(String valor){Set<Character>s=new HashSet<>();if(valor!=null)for(char c:valor.toUpperCase(Locale.ROOT).toCharArray())if("WUBRG".indexOf(c)>=0)s.add(c);return s;}
    private static String normalizarFormato(String nome){return nome==null?"commander":nome.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");}
}

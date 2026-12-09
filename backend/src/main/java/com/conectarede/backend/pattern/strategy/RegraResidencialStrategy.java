package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;
import org.springframework.stereotype.Component;

@Component
public class RegraResidencialStrategy implements RegraAcessoStrategy {

    @Override
    public TipoAcesso getTipoAcesso() {
        return TipoAcesso.RESIDENCIAL;
    }

    @Override
    public String avaliar(Solicitacao solicitacao) {
        if (solicitacao.getPotenciaKw() <= 15.0) {
            return "Conexão em baixa tensão aprovada automaticamente (até 15 kW).";
        }
        return "Potência residencial acima de 15 kW: requer vistoria técnica de carga.";
    }
}
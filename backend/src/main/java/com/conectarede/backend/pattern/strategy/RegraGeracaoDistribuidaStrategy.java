package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;
import org.springframework.stereotype.Component;

@Component
public class RegraGeracaoDistribuidaStrategy implements RegraAcessoStrategy {

    @Override
    public TipoAcesso getTipoAcesso() {
        return TipoAcesso.GERACAO_DISTRIBUIDA;
    }

    @Override
    public String avaliar(Solicitacao solicitacao) {
        if (solicitacao.getPotenciaKw() <= 75.0) {
            return "Microgeração distribuída (até 75 kW): análise de inversão de fluxo simplificada.";
        }
        return "Minigeração distribuída (acima de 75 kW): requer parecer de acesso e estudo de fluxo de potência.";
    }
}
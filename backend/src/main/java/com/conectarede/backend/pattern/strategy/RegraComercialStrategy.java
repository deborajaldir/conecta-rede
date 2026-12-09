package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;
import org.springframework.stereotype.Component;

@Component
public class RegraComercialStrategy implements RegraAcessoStrategy {

    @Override
    public TipoAcesso getTipoAcesso() {
        return TipoAcesso.COMERCIAL;
    }

    @Override
    public String avaliar(Solicitacao solicitacao) {
        if (solicitacao.getPotenciaKw() <= 75.0) {
            return "Atendimento comercial padrão em rede secundária (até 75 kW).";
        }
        return "Demanda comercial acima de 75 kW: necessário estudo de transformador exclusivo.";
    }
}
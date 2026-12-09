package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;
import org.springframework.stereotype.Component;

@Component
public class RegraIndustrialStrategy implements RegraAcessoStrategy {

    @Override
    public TipoAcesso getTipoAcesso() {
        return TipoAcesso.INDUSTRIAL;
    }

    @Override
    public String avaliar(Solicitacao solicitacao) {
        return "Acesso industrial (" + solicitacao.getPotenciaKw() + " kW): obrigatório estudo de impacto na subestação e proteção.";
    }
}
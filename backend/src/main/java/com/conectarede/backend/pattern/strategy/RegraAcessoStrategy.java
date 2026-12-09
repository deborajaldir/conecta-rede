package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;

public interface RegraAcessoStrategy {
    TipoAcesso getTipoAcesso();
    String avaliar(Solicitacao solicitacao);
}
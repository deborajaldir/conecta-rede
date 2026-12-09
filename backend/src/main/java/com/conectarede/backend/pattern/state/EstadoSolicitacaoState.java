package com.conectarede.backend.pattern.state;

import com.conectarede.backend.model.StatusSolicitacao;

public interface EstadoSolicitacaoState {
    void validarTransicao(StatusSolicitacao proximoStatus);
}
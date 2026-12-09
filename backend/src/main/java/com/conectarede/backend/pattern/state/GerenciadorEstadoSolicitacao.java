package com.conectarede.backend.pattern.state;

import com.conectarede.backend.model.StatusSolicitacao;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@Component
public class GerenciadorEstadoSolicitacao {

    private final Map<StatusSolicitacao, EstadoSolicitacaoState> estados = new EnumMap<>(StatusSolicitacao.class);

    public GerenciadorEstadoSolicitacao() {
        estados.put(StatusSolicitacao.RECEBIDA, criarEstado(StatusSolicitacao.RECEBIDA, Set.of(StatusSolicitacao.EM_ANALISE)));
        estados.put(StatusSolicitacao.EM_ANALISE, criarEstado(StatusSolicitacao.EM_ANALISE, Set.of(StatusSolicitacao.APROVADA, StatusSolicitacao.REJEITADA)));
        estados.put(StatusSolicitacao.APROVADA, criarEstado(StatusSolicitacao.APROVADA, Set.of(StatusSolicitacao.CONCLUIDA)));
        estados.put(StatusSolicitacao.REJEITADA, criarEstado(StatusSolicitacao.REJEITADA, Set.of()));
        estados.put(StatusSolicitacao.CONCLUIDA, criarEstado(StatusSolicitacao.CONCLUIDA, Set.of()));
    }

    public void validarTransicao(StatusSolicitacao statusAtual, StatusSolicitacao novoStatus) {
        if (novoStatus == null) {
            throw new IllegalArgumentException("O novo status não pode ser nulo.");
        }
        EstadoSolicitacaoState state = estados.get(statusAtual);
        if (state == null) {
            throw new IllegalStateException("Estado atual desconhecido: " + statusAtual);
        }
        state.validarTransicao(novoStatus);
    }

    private EstadoSolicitacaoState criarEstado(StatusSolicitacao atual, Set<StatusSolicitacao> permitidos) {
        return proximo -> {
            if (!permitidos.contains(proximo)) {
                throw new IllegalStateException(
                        "Transição inválida: não é possível alterar o estado de " + atual + " para " + proximo + "."
                );
            }
        };
    }
}
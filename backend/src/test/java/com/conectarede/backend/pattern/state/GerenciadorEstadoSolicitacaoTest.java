package com.conectarede.backend.pattern.state;

import com.conectarede.backend.model.StatusSolicitacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GerenciadorEstadoSolicitacaoTest {

    private final GerenciadorEstadoSolicitacao gerenciador = new GerenciadorEstadoSolicitacao();

    @ParameterizedTest(name = "{0} -> {1} é permitida")
    @CsvSource({
            "RECEBIDA, EM_ANALISE",
            "EM_ANALISE, APROVADA",
            "EM_ANALISE, REJEITADA",
            "APROVADA, CONCLUIDA"
    })
    @DisplayName("Deve permitir todas as transições válidas")
    void devePermitirTransicoesValidas(StatusSolicitacao atual, StatusSolicitacao proximo) {
        assertDoesNotThrow(() -> gerenciador.validarTransicao(atual, proximo));
    }

    @ParameterizedTest(name = "{0} -> {1} é bloqueada")
    @CsvSource({
            "RECEBIDA, RECEBIDA",
            "RECEBIDA, APROVADA",
            "RECEBIDA, REJEITADA",
            "RECEBIDA, CONCLUIDA",
            "EM_ANALISE, RECEBIDA",
            "EM_ANALISE, CONCLUIDA",
            "APROVADA, REJEITADA",
            "REJEITADA, EM_ANALISE",
            "REJEITADA, APROVADA",
            "CONCLUIDA, RECEBIDA",
            "CONCLUIDA, EM_ANALISE"
    })
    @DisplayName("Deve bloquear transições inválidas, incluindo saídas de estados finais")
    void deveBloquearTransicoesInvalidas(StatusSolicitacao atual, StatusSolicitacao proximo) {
        assertThrows(IllegalStateException.class, () -> gerenciador.validarTransicao(atual, proximo));
    }

    @Test
    @DisplayName("Deve rejeitar novo status nulo")
    void deveRejeitarStatusNulo() {
        assertThrows(IllegalArgumentException.class,
                () -> gerenciador.validarTransicao(StatusSolicitacao.RECEBIDA, null));
    }
}
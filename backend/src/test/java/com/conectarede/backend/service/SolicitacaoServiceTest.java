package com.conectarede.backend.service;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.Solicitante;
import com.conectarede.backend.model.StatusSolicitacao;
import com.conectarede.backend.model.TipoAcesso;
import com.conectarede.backend.pattern.state.GerenciadorEstadoSolicitacao;
import com.conectarede.backend.pattern.strategy.*;
import com.conectarede.backend.repository.SolicitacaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SolicitacaoServiceTest {

    @Mock
    private SolicitacaoRepository repository;

    private SolicitacaoService service;

    @BeforeEach
    void setUp() {
        List<RegraAcessoStrategy> strategies = List.of(
                new RegraResidencialStrategy(),
                new RegraComercialStrategy(),
                new RegraIndustrialStrategy(),
                new RegraGeracaoDistribuidaStrategy()
        );
        GerenciadorEstadoSolicitacao gerenciadorEstado = new GerenciadorEstadoSolicitacao();
        service = new SolicitacaoService(repository, strategies, gerenciadorEstado);
    }

    @Test
    @DisplayName("Deve aplicar regra residencial automática para potência até 15 kW")
    void deveCriarSolicitacaoResidencialBaixaPotencia() {
        when(repository.save(any(Solicitacao.class))).thenAnswer(inv -> {
            Solicitacao s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        Solicitante solicitante = new Solicitante(null, "Carlos Souza", "111.222.333-44", "carlos@email.com");
        Solicitacao nova = new Solicitacao(null, solicitante, "Palhoça - SC", TipoAcesso.RESIDENCIAL, 10.0, null, null, null);

        Solicitacao salva = service.criar(nova);

        assertNotNull(salva.getId());
        assertEquals(StatusSolicitacao.RECEBIDA, salva.getStatus());
        assertEquals("Conexão em baixa tensão aprovada automaticamente (até 15 kW).", salva.getResultadoRegra());
    }

    @Test
    @DisplayName("Deve aplicar regra industrial exigindo estudo de impacto na subestação")
    void deveCriarSolicitacaoIndustrial() {
        when(repository.save(any(Solicitacao.class))).thenAnswer(inv -> inv.getArgument(0));

        Solicitante solicitante = new Solicitante(null, "Metalúrgica Sul", "99.888.777/0001-66", "eng@metsul.com");
        Solicitacao nova = new Solicitacao(null, solicitante, "Joinville - SC", TipoAcesso.INDUSTRIAL, 500.0, null, null, null);

        Solicitacao salva = service.criar(nova);

        assertTrue(salva.getResultadoRegra().contains("estudo de impacto na subestação"));
    }

    @Test
    @DisplayName("Deve permitir fluxo válido de estados: RECEBIDA -> EM_ANALISE -> APROVADA -> CONCLUIDA")
    void devePermitirTransicoesValidasDeEstado() {
        Solicitante solicitante = new Solicitante(null, "Mariana Lima", "555.666.777-88", "mari@email.com");
        Solicitacao existente = new Solicitacao(1L, solicitante, "Biguaçu - SC", TipoAcesso.COMERCIAL, 50.0, StatusSolicitacao.RECEBIDA, "", null);

        when(repository.findById(1L)).thenReturn(Optional.of(existente));
        when(repository.save(any(Solicitacao.class))).thenAnswer(inv -> inv.getArgument(0));

        service.atualizarStatus(1L, StatusSolicitacao.EM_ANALISE);
        assertEquals(StatusSolicitacao.EM_ANALISE, existente.getStatus());

        service.atualizarStatus(1L, StatusSolicitacao.APROVADA);
        assertEquals(StatusSolicitacao.APROVADA, existente.getStatus());

        service.atualizarStatus(1L, StatusSolicitacao.CONCLUIDA);
        assertEquals(StatusSolicitacao.CONCLUIDA, existente.getStatus());
    }

    @Test
    @DisplayName("Deve bloquear transição inválida: pular direto de RECEBIDA para APROVADA")
    void deveBloquearTransicaoInvalida() {
        Solicitante solicitante = new Solicitante(null, "João Pedro", "222.333.444-55", "joao@email.com");
        Solicitacao existente = new Solicitacao(1L, solicitante, "Florianópolis - SC", TipoAcesso.RESIDENCIAL, 20.0, StatusSolicitacao.RECEBIDA, "", null);

        when(repository.findById(1L)).thenReturn(Optional.of(existente));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> service.atualizarStatus(1L, StatusSolicitacao.APROVADA)
        );

        assertTrue(exception.getMessage().contains("Transição inválida"));
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar ID inexistente")
    void deveLancarExcecaoParaIdInexistente() {
        when(repository.findById(999L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> service.buscarPorId(999L));
    }
}
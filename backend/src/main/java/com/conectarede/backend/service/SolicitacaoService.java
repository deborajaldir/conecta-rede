package com.conectarede.backend.service;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.Solicitante;
import com.conectarede.backend.model.StatusSolicitacao;
import com.conectarede.backend.model.TipoAcesso;
import com.conectarede.backend.pattern.state.GerenciadorEstadoSolicitacao;
import com.conectarede.backend.pattern.strategy.RegraAcessoStrategy;
import com.conectarede.backend.repository.SolicitacaoRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SolicitacaoService {

    private final SolicitacaoRepository repository;
    private final Map<TipoAcesso, RegraAcessoStrategy> estrategias;
    private final GerenciadorEstadoSolicitacao gerenciadorEstado;

    public SolicitacaoService(
            SolicitacaoRepository repository,
            List<RegraAcessoStrategy> strategies,
            GerenciadorEstadoSolicitacao gerenciadorEstado) {
        this.repository = repository;
        this.estrategias = strategies.stream()
                .collect(Collectors.toMap(RegraAcessoStrategy::getTipoAcesso, Function.identity()));
        this.gerenciadorEstado = gerenciadorEstado;
    }

    @PostConstruct
    public void carregarDadosIniciais() {
        if (repository.count() == 0) {
            Solicitante s1 = new Solicitante(null, "Ana Silva", "123.456.789-00", "ana.silva@email.com");
            criar(new Solicitacao(null, s1, "Florianópolis - SC", TipoAcesso.RESIDENCIAL, 12.0, null, null, null));

            Solicitante s2 = new Solicitante(null, "Padaria Central Ltda", "12.345.678/0001-99", "contato@padariacentral.com");
            criar(new Solicitacao(null, s2, "São José - SC", TipoAcesso.COMERCIAL, 85.0, null, null, null));
        }
    }

    public Solicitacao criar(Solicitacao solicitacao) {
        RegraAcessoStrategy strategy = estrategias.get(solicitacao.getTipoAcesso());
        if (strategy == null) {
            throw new IllegalArgumentException("Tipo de acesso não suportado: " + solicitacao.getTipoAcesso());
        }

        solicitacao.setStatus(StatusSolicitacao.RECEBIDA);
        solicitacao.setResultadoRegra(strategy.avaliar(solicitacao));
        solicitacao.setDataCriacao(LocalDateTime.now());

        return repository.save(solicitacao);
    }

    public List<Solicitacao> listarTodas() {
        return repository.findAll();
    }

    public Solicitacao buscarPorId(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Solicitação não encontrada com ID: " + id));
    }

    public Solicitacao atualizarStatus(Long id, StatusSolicitacao novoStatus) {
        Solicitacao solicitacao = buscarPorId(id);
        gerenciadorEstado.validarTransicao(solicitacao.getStatus(), novoStatus);
        solicitacao.setStatus(novoStatus);
        return repository.save(solicitacao);
    }
}
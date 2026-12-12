package com.conectarede.backend.pattern.strategy;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.TipoAcesso;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RegraAcessoStrategyTest {

    private Solicitacao solicitacao(TipoAcesso tipo, double kw) {
        Solicitacao s = new Solicitacao();
        s.setTipoAcesso(tipo);
        s.setPotenciaKw(kw);
        return s;
    }

    @ParameterizedTest
    @ValueSource(doubles = {5.0, 15.0})
    @DisplayName("Residencial até 15 kW (inclusive) é aprovada automaticamente")
    void residencialAteLimite(double kw) {
        String r = new RegraResidencialStrategy().avaliar(solicitacao(TipoAcesso.RESIDENCIAL, kw));
        assertTrue(r.contains("aprovada automaticamente"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {15.1, 20.0})
    @DisplayName("Residencial acima de 15 kW exige vistoria técnica")
    void residencialAcimaDoLimite(double kw) {
        String r = new RegraResidencialStrategy().avaliar(solicitacao(TipoAcesso.RESIDENCIAL, kw));
        assertTrue(r.contains("vistoria técnica"));
    }

    // ---------- COMERCIAL (limite: 75 kW) ----------

    @ParameterizedTest
    @ValueSource(doubles = {30.0, 75.0})
    @DisplayName("Comercial até 75 kW (inclusive) tem atendimento padrão")
    void comercialAteLimite(double kw) {
        String r = new RegraComercialStrategy().avaliar(solicitacao(TipoAcesso.COMERCIAL, kw));
        assertTrue(r.contains("Atendimento comercial padrão"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {75.1, 120.0})
    @DisplayName("Comercial acima de 75 kW exige estudo de transformador exclusivo")
    void comercialAcimaDoLimite(double kw) {
        String r = new RegraComercialStrategy().avaliar(solicitacao(TipoAcesso.COMERCIAL, kw));
        assertTrue(r.contains("estudo de transformador exclusivo"));
    }

    // ---------- GERAÇÃO DISTRIBUÍDA (limite: 75 kW) ----------

    @ParameterizedTest
    @ValueSource(doubles = {10.0, 75.0})
    @DisplayName("Geração distribuída até 75 kW (inclusive) é microgeração")
    void microgeracao(double kw) {
        String r = new RegraGeracaoDistribuidaStrategy().avaliar(solicitacao(TipoAcesso.GERACAO_DISTRIBUIDA, kw));
        assertTrue(r.contains("Microgeração"));
    }

    @ParameterizedTest
    @ValueSource(doubles = {75.1, 200.0})
    @DisplayName("Geração distribuída acima de 75 kW é minigeração")
    void minigeracao(double kw) {
        String r = new RegraGeracaoDistribuidaStrategy().avaliar(solicitacao(TipoAcesso.GERACAO_DISTRIBUIDA, kw));
        assertTrue(r.contains("Minigeração"));
    }

    // ---------- INDUSTRIAL (sempre exige estudo) ----------

    @ParameterizedTest
    @ValueSource(doubles = {1.0, 500.0})
    @DisplayName("Industrial sempre exige estudo de impacto e informa a potência")
    void industrialSempreExigeEstudo(double kw) {
        String r = new RegraIndustrialStrategy().avaliar(solicitacao(TipoAcesso.INDUSTRIAL, kw));
        assertTrue(r.contains("estudo de impacto na subestação"));
        assertTrue(r.contains(String.valueOf(kw)));
    }

    // ---------- TIPO DECLARADO POR CADA STRATEGY ----------

    @Test
    @DisplayName("Cada strategy deve declarar o tipo de acesso que atende")
    void cadaStrategyDeveInformarSeuTipo() {
        assertEquals(TipoAcesso.RESIDENCIAL, new RegraResidencialStrategy().getTipoAcesso());
        assertEquals(TipoAcesso.COMERCIAL, new RegraComercialStrategy().getTipoAcesso());
        assertEquals(TipoAcesso.INDUSTRIAL, new RegraIndustrialStrategy().getTipoAcesso());
        assertEquals(TipoAcesso.GERACAO_DISTRIBUIDA, new RegraGeracaoDistribuidaStrategy().getTipoAcesso());
    }
}
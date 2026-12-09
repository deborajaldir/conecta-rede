package com.conectarede.backend.controller;

import com.conectarede.backend.model.Solicitacao;
import com.conectarede.backend.model.StatusSolicitacao;
import com.conectarede.backend.service.SolicitacaoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/solicitacoes")
@CrossOrigin(origins = "*")
public class SolicitacaoController {

    private final SolicitacaoService service;

    public SolicitacaoController(SolicitacaoService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Solicitacao> criar(@Valid @RequestBody Solicitacao solicitacao) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(solicitacao));
    }

    @GetMapping
    public ResponseEntity<List<Solicitacao>> listar() {
        return ResponseEntity.ok(service.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Solicitacao> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Solicitacao> atualizarStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String statusStr = body.get("status");
        if (statusStr == null || statusStr.isBlank()) {
            throw new IllegalArgumentException("O campo 'status' é obrigatório.");
        }
        StatusSolicitacao novoStatus = StatusSolicitacao.valueOf(statusStr.toUpperCase());
        return ResponseEntity.ok(service.atualizarStatus(id, novoStatus));
    }
}
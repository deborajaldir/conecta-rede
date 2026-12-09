package com.conectarede.backend.model;

import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "solicitacoes")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Solicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "solicitante_id", nullable = false)
    @NotNull(message = "Os dados do solicitante são obrigatórios")
    @Valid
    private Solicitante solicitante;

    @NotBlank(message = "A localidade é obrigatória")
    private String localidade;

    @Enumerated(EnumType.STRING)
    @NotNull(message = "O tipo de acesso é obrigatório")
    private TipoAcesso tipoAcesso;

    @NotNull(message = "A potência solicitada é obrigatória")
    @Positive(message = "A potência solicitada deve ser maior que zero")
    private Double potenciaKw;

    @Enumerated(EnumType.STRING)
    private StatusSolicitacao status;

    @Column(length = 500)
    private String resultadoRegra;

    private LocalDateTime dataCriacao;
}
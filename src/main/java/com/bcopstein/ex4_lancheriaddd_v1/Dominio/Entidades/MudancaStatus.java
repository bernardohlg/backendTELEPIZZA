package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades;

import java.time.LocalDateTime;

// UC9: cada mudanca de estado do pedido fica registrada (estado + data/hora em que ocorreu)
public record MudancaStatus(Pedido.Status status, LocalDateTime dataHora) {}

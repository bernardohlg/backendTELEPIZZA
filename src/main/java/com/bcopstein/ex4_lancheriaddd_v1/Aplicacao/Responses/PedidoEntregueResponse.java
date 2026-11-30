package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses;

import java.time.LocalDateTime;

// UC10: um pedido entregue (valor em centavos)
public record PedidoEntregueResponse(long id, String cpfCliente, String enderecoEntrega,
        double valorCobrado, LocalDateTime dataHoraPagamento, LocalDateTime dataHoraEntrega) {}

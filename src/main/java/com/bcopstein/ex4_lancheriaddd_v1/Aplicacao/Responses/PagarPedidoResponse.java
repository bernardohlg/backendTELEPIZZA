package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses;

import java.time.LocalDateTime;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC9: resultado do pagamento - numero do pedido, status PAGO, valor (centavos),
// data/hora do pagamento e a mensagem para o cliente
public record PagarPedidoResponse(long id, Pedido.Status status, double valorCobrado,
        LocalDateTime dataHoraPagamento, String mensagem) {}

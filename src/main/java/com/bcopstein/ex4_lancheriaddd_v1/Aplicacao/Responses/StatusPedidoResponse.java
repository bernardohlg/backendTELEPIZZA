package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC7/UC8: numero do pedido, status atual e valor cobrado (em centavos)
public record StatusPedidoResponse(long id, Pedido.Status status, double valorCobrado) {}

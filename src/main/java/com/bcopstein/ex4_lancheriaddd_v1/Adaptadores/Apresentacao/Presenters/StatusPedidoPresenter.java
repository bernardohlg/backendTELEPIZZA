package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.StatusPedidoResponse;

// JSON devolvido pelos UC7 e UC8 (valor em centavos)
public record StatusPedidoPresenter(long id, String status, double valorCobrado) {
    public static StatusPedidoPresenter de(StatusPedidoResponse r) {
        return new StatusPedidoPresenter(r.id(), r.status().name(), r.valorCobrado());
    }
}

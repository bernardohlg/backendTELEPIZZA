package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters;

import java.time.LocalDateTime;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PedidoEntregueResponse;

// JSON de cada pedido devolvido pelo UC10 (valor em centavos, datas no formato ISO)
public record PedidoEntreguePresenter(long id, String cpfCliente, String enderecoEntrega, double valorCobrado,
        String dataHoraPagamento, String dataHoraEntrega) {
    public static PedidoEntreguePresenter de(PedidoEntregueResponse r) {
        return new PedidoEntreguePresenter(r.id(), r.cpfCliente(), r.enderecoEntrega(), r.valorCobrado(),
                texto(r.dataHoraPagamento()), texto(r.dataHoraEntrega()));
    }

    private static String texto(LocalDateTime dataHora) {
        return dataHora == null ? null : dataHora.toString();
    }
}

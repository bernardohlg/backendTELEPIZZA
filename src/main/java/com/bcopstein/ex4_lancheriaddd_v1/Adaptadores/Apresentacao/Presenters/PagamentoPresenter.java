package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PagarPedidoResponse;

// JSON devolvido pelo UC9 (valor em centavos, data/hora no formato ISO)
public record PagamentoPresenter(long id, String status, double valorCobrado, String dataHoraPagamento,
        String mensagem) {
    public static PagamentoPresenter de(PagarPedidoResponse r) {
        return new PagamentoPresenter(r.id(), r.status().name(), r.valorCobrado(),
                r.dataHoraPagamento() == null ? null : r.dataHoraPagamento().toString(), r.mensagem());
    }
}

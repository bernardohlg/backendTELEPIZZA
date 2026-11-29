package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.StatusPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

// UC7: cliente solicita o status do seu pedido a partir do numero do pedido.
// Retorna null se o pedido nao existir.
@Component
public class SolicitarStatusPedidoUC {
    private final PedidoService pedidoService;

    public SolicitarStatusPedidoUC(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    public StatusPedidoResponse run(long idPedido) {
        Pedido pedido = pedidoService.recuperaPedido(idPedido);
        if (pedido == null) {
            return null;
        }
        return new StatusPedidoResponse(pedido.getId(), pedido.getStatus(), pedido.getValorCobrado());
    }
}

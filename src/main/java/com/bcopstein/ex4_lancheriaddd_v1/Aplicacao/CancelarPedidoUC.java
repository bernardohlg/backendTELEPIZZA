package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.StatusPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

// UC8: cliente solicita o cancelamento de um pedido APROVADO, mas ainda nao pago.
// - pedido inexistente      -> retorna null
// - pedido em outro status  -> IllegalStateException (ex: ja PAGO, ja CANCELADO)
// - pedido APROVADO         -> status vira CANCELADO e os ingredientes voltam ao estoque
@Component
public class CancelarPedidoUC {
    private final PedidoService pedidoService;

    public CancelarPedidoUC(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    public StatusPedidoResponse run(long idPedido) {
        Pedido pedido = pedidoService.recuperaPedido(idPedido);
        if (pedido == null) {
            return null;
        }
        pedidoService.cancelaPedido(pedido);
        return new StatusPedidoResponse(pedido.getId(), pedido.getStatus(), pedido.getValorCobrado());
    }
}

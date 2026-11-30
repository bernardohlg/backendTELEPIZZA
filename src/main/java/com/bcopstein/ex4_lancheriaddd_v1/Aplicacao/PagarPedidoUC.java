package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PagarPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PagamentoService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

// UC9: cliente paga um pedido APROVADO.
// - pedido inexistente      -> retorna null
// - pedido em outro status  -> IllegalStateException (ex: ja PAGO, CANCELADO)
// - pedido APROVADO         -> status PAGO (com data/hora) e o pedido vai para a fila da cozinha;
//                              dali segue sozinho: AGUARDANDO, PREPARACAO, PRONTO, TRANSPORTE, ENTREGUE
@Component
public class PagarPedidoUC {
    private final PedidoService pedidoService;
    private final PagamentoService pagamentoService;

    public PagarPedidoUC(PedidoService pedidoService, PagamentoService pagamentoService) {
        this.pedidoService = pedidoService;
        this.pagamentoService = pagamentoService;
    }

    public PagarPedidoResponse run(long idPedido) {
        Pedido pedido = pedidoService.recuperaPedido(idPedido);
        if (pedido == null) {
            return null;
        }
        pagamentoService.pagaPedido(pedido);
        return new PagarPedidoResponse(pedido.getId(), Pedido.Status.PAGO, pedido.getValorCobrado(),
                pedido.getDataHoraPagamento(),
                "Pagamento efetuado. Seu pedido numero " + pedido.getId() + " foi encaminhado para a cozinha.");
    }
}

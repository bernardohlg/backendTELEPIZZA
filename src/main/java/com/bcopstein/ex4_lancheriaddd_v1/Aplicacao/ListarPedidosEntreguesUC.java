package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PedidoEntregueResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

// UC10: lista os pedidos entregues entre duas datas (inclusive), pela data/hora em que viraram ENTREGUE.
// cpfCliente e opcional: se informado, lista so os pedidos daquele cliente.
// Datas invertidas ou ausentes -> IllegalArgumentException.
@Component
public class ListarPedidosEntreguesUC {
    private final PedidoService pedidoService;

    public ListarPedidosEntreguesUC(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    public List<PedidoEntregueResponse> run(LocalDate inicio, LocalDate fim, String cpfCliente) {
        return pedidoService.pedidosEntreguesEntre(inicio, fim, cpfCliente).stream()
                .map(p -> new PedidoEntregueResponse(
                        p.getId(),
                        p.getCliente() == null ? null : p.getCliente().getCpf(),
                        p.getEnderecoEntrega(),
                        p.getValorCobrado(),
                        p.getDataHoraPagamento(),
                        p.dataHoraDoStatus(Pedido.Status.ENTREGUE)))
                .toList();
    }
}

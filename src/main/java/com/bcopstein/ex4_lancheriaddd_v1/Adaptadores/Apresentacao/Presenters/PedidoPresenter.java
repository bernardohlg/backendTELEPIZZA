package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters;

import java.util.List;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.SubmeterPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// O que o cliente recebe em JSON (valores em centavos)
public record PedidoPresenter(
        long id,
        String status,
        boolean aprovado,
        String enderecoEntrega,
        List<ItemPresenter> itens,
        double valor,
        double desconto,
        double impostos,
        double valorCobrado,
        List<ItemPresenter> itensIndisponiveis) {

    public record ItemPresenter(long produtoId, String descricao, int quantidade, int precoUnitario) {
        static ItemPresenter de(ItemPedido i) {
            return new ItemPresenter(i.getItem().getId(), i.getItem().getDescricao(), i.getQuantidade(),
                    i.getItem().getPreco());
        }
    }

    public static PedidoPresenter de(SubmeterPedidoResponse r) {
        Pedido p = r.pedido();
        return new PedidoPresenter(p.getId(), p.getStatus().name(), r.aprovado(), p.getEnderecoEntrega(),
                p.getItens().stream().map(ItemPresenter::de).toList(),
                p.getValor(), p.getDesconto(), p.getImpostos(), p.getValorCobrado(),
                r.itensIndisponiveis().stream().map(ItemPresenter::de).toList());
    }
}

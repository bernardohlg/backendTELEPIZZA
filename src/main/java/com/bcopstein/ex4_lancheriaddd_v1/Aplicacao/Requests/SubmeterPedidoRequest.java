package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests;

import java.util.List;

// Corpo JSON do POST /pedidos/submeter
// Ex: { "cpfCliente": "9001", "enderecoEntrega": "Rua X, 10",
//       "itens": [ { "produtoId": 1, "quantidade": 2 } ] }
public record SubmeterPedidoRequest(String cpfCliente, String enderecoEntrega, List<Item> itens) {
    public record Item(long produtoId, int quantidade) {}
}

package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados;

import java.util.Map;

public interface EstoqueRepository {
    // chave = id do ingrediente, valor = quantidade (porcoes) disponivel
    Map<Long, Integer> recuperaEstoque();

    // chave = id do ingrediente, valor = quantidade a retirar do estoque
    void baixaEstoque(Map<Long, Integer> consumo);

    // UC8: devolve ao estoque os ingredientes reservados por um pedido cancelado
    void devolveEstoque(Map<Long, Integer> consumo);
}

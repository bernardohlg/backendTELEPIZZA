package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados;

import java.time.LocalDateTime;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

public interface PedidoRepository {
    // Salva o pedido e devolve o id gerado
    long salva(Pedido pedido);

    // Quantos pedidos o cliente fez a partir de uma data (usado no desconto de fidelidade)
    int quantidadePedidosDesde(String cpfCliente, LocalDateTime desde);

    // UC7/UC8: recupera um pedido pelo numero (null se nao existir)
    Pedido recuperaPorId(long id);

    // UC8 (e futuramente UC9): grava o novo status do pedido
    void atualizaStatus(long id, Pedido.Status status);
}

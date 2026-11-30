package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados;

import java.time.LocalDateTime;
import java.util.List;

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

    // UC9: grava o novo status e registra a mudanca no historico (estado + data/hora)
    void registraMudancaStatus(long id, Pedido.Status status, LocalDateTime dataHora);

    // UC9: grava o pagamento (status PAGO + data/hora do pagamento) e registra no historico
    void registraPagamento(long id, LocalDateTime dataHora);

    // UC10: pedidos que passaram para ENTREGUE no intervalo [inicio, fim)
    List<Pedido> recuperaEntreguesEntre(LocalDateTime inicio, LocalDateTime fim);
}

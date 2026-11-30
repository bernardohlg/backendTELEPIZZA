package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC9: servico de pagamento. Cobra o pedido pelo meio de pagamento, marca como PAGO
// (gravando status + data/hora) e encaminha o pedido para a fila da cozinha.
@Service
public class PagamentoService {
    private final MeioPagamento meioPagamento;
    private final PedidoRepository pedidoRepository;
    private final ICozinhaService cozinhaService;

    public PagamentoService(MeioPagamento meioPagamento, PedidoRepository pedidoRepository,
            ICozinhaService cozinhaService) {
        this.meioPagamento = meioPagamento;
        this.pedidoRepository = pedidoRepository;
        this.cozinhaService = cozinhaService;
    }

    // Lanca IllegalStateException se o pedido nao estiver APROVADO ou se o pagamento for recusado
    public Pedido pagaPedido(Pedido pedido) {
        if (!pedido.podeSerPago())
            throw new IllegalStateException("Pedido " + pedido.getId() + " esta " + pedido.getStatus()
                    + " e nao pode ser pago");
        if (!meioPagamento.efetuaPagamento(pedido))
            throw new IllegalStateException("Pagamento do pedido " + pedido.getId() + " foi recusado");

        LocalDateTime agora = LocalDateTime.now();
        pedido.pagar(agora);
        pedidoRepository.registraPagamento(pedido.getId(), agora);
        cozinhaService.chegadaDePedido(pedido);
        return pedido;
    }
}

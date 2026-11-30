package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PagarPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Ingrediente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Produto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Receita;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.DescontosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.EstoqueService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.ICozinhaService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.ImpostosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.MeioPagamento;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PagamentoService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

/*
 * Driver de teste UNITARIO do caso de uso UC9 (Pagar pedido).
 * Repositorio, meio de pagamento e cozinha substituidos por mocks (Mockito).
 *
 * Cenario base: pedido 42 do cliente 9001 com 2 x "Pizza A", valor cobrado 11000 centavos.
 *
 * Casos de teste:
 * CT1 - Pedido APROVADO e pagamento aceito -> resposta com status PAGO, valor 11000,
 *       data/hora do pagamento e mensagem com o numero do pedido; pagamento gravado
 *       no repositorio e pedido encaminhado para a cozinha.
 * CT2 - Pedido ja PAGO      -> IllegalStateException, nada cobrado, nada gravado, cozinha nao acionada.
 * CT3 - Pedido CANCELADO    -> IllegalStateException, nada cobrado, nada gravado.
 * CT4 - Pagamento recusado  -> IllegalStateException, pedido continua APROVADO, nada gravado.
 * CT5 - Pedido inexistente  -> devolve null, nada cobrado.
 * CT6 - O pagamento fica no historico do pedido (estado PAGO + data/hora).
 */
class PagarPedidoUCTest {
    private PedidoRepository pedidoRepo;
    private MeioPagamento meioPagamento;
    private ICozinhaService cozinha;
    private PagarPedidoUC pagarUC;

    @BeforeEach
    void setUp() {
        pedidoRepo = mock(PedidoRepository.class);
        meioPagamento = mock(MeioPagamento.class);
        cozinha = mock(ICozinhaService.class);
        PedidoService pedidoService = new PedidoService(mock(EstoqueService.class), mock(ImpostosService.class),
                mock(DescontosService.class), pedidoRepo, mock(ProdutosRepository.class));
        PagamentoService pagamentoService = new PagamentoService(meioPagamento, pedidoRepo, cozinha);
        pagarUC = new PagarPedidoUC(pedidoService, pagamentoService);
        when(meioPagamento.efetuaPagamento(any())).thenReturn(true);
    }

    private Pedido pedidoCom(Pedido.Status status) {
        Cliente cliente = new Cliente("9001", "Huguinho", "5199", "Rua das Flores, 100", "h@email.com");
        Receita receita = new Receita(1, "Receita A",
                List.of(new Ingrediente(1, "Disco"), new Ingrediente(2, "Queijo")));
        Produto produto = new Produto(1, "Pizza A", receita, 5000);
        return new Pedido(42, cliente, "Rua das Flores, 100", LocalDateTime.now(), null,
                List.of(new ItemPedido(produto, 2)), status, 10000, 0, 1000, 11000);
    }

    @Test
    void ct1_pagaPedidoAprovado() {
        Pedido pedido = pedidoCom(Pedido.Status.APROVADO);
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedido);

        PagarPedidoResponse r = pagarUC.run(42);

        assertEquals(42, r.id());
        assertEquals(Pedido.Status.PAGO, r.status());
        assertEquals(11000, r.valorCobrado());
        assertNotNull(r.dataHoraPagamento());
        assertTrue(r.mensagem().contains("42"));
        verify(meioPagamento).efetuaPagamento(pedido);
        verify(pedidoRepo).registraPagamento(42, r.dataHoraPagamento());
        verify(cozinha).chegadaDePedido(pedido);
    }

    @Test
    void ct2_naoPagaPedidoJaPago() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.PAGO));
        assertThrows(IllegalStateException.class, () -> pagarUC.run(42));
        verify(meioPagamento, never()).efetuaPagamento(any());
        verify(pedidoRepo, never()).registraPagamento(anyLong(), any());
        verify(cozinha, never()).chegadaDePedido(any());
    }

    @Test
    void ct3_naoPagaPedidoCancelado() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.CANCELADO));
        assertThrows(IllegalStateException.class, () -> pagarUC.run(42));
        verify(meioPagamento, never()).efetuaPagamento(any());
        verify(pedidoRepo, never()).registraPagamento(anyLong(), any());
    }

    @Test
    void ct4_pagamentoRecusado() {
        Pedido pedido = pedidoCom(Pedido.Status.APROVADO);
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedido);
        when(meioPagamento.efetuaPagamento(any())).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> pagarUC.run(42));
        assertEquals(Pedido.Status.APROVADO, pedido.getStatus());
        assertNull(pedido.getDataHoraPagamento());
        verify(pedidoRepo, never()).registraPagamento(anyLong(), any());
        verify(cozinha, never()).chegadaDePedido(any());
    }

    @Test
    void ct5_pagaPedidoInexistente() {
        when(pedidoRepo.recuperaPorId(99)).thenReturn(null);
        assertNull(pagarUC.run(99));
        verify(meioPagamento, never()).efetuaPagamento(any());
    }

    @Test
    void ct6_pagamentoFicaNoHistorico() {
        Pedido pedido = pedidoCom(Pedido.Status.APROVADO);
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedido);

        PagarPedidoResponse r = pagarUC.run(42);

        assertEquals(1, pedido.getHistorico().size());
        assertEquals(Pedido.Status.PAGO, pedido.getHistorico().get(0).status());
        assertEquals(r.dataHoraPagamento(), pedido.dataHoraDoStatus(Pedido.Status.PAGO));
    }
}

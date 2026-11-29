package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.StatusPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.EstoqueRepository;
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
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.ImpostosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

/*
 * Driver de teste UNITARIO dos casos de uso UC7 (Solicitar status de pedido)
 * e UC8 (Cancelar pedido). Repositorios substituidos por mocks (Mockito).
 *
 * Cenario base: pedido 42 do cliente 9001 com 2 x "Pizza A" (ingredientes 1 e 2),
 * valor cobrado 11000 centavos.
 *
 * Casos de teste UC7:
 * CT1 - Pedido existente APROVADO -> devolve id 42, status APROVADO e valor 11000.
 * CT2 - Pedido inexistente        -> devolve null.
 *
 * Casos de teste UC8:
 * CT3 - Pedido APROVADO   -> status vira CANCELADO, status gravado no repositorio
 *                            e ingredientes devolvidos ao estoque (2 de cada).
 * CT4 - Pedido PAGO       -> IllegalStateException, nada gravado, estoque intacto.
 * CT5 - Pedido ja CANCELADO -> IllegalStateException (nao cancela duas vezes).
 * CT6 - Pedido inexistente  -> devolve null, nada gravado.
 */
class StatusECancelamentoPedidoUCTest {
    private PedidoRepository pedidoRepo;
    private EstoqueRepository estoqueRepo;
    private SolicitarStatusPedidoUC statusUC;
    private CancelarPedidoUC cancelarUC;

    @BeforeEach
    void setUp() {
        pedidoRepo = mock(PedidoRepository.class);
        estoqueRepo = mock(EstoqueRepository.class);
        EstoqueService estoqueService = new EstoqueService(estoqueRepo);
        PedidoService pedidoService = new PedidoService(estoqueService, mock(ImpostosService.class),
                mock(DescontosService.class), pedidoRepo, mock(ProdutosRepository.class));
        statusUC = new SolicitarStatusPedidoUC(pedidoService);
        cancelarUC = new CancelarPedidoUC(pedidoService);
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
    void ct1_statusDePedidoExistente() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.APROVADO));
        StatusPedidoResponse r = statusUC.run(42);
        assertEquals(42, r.id());
        assertEquals(Pedido.Status.APROVADO, r.status());
        assertEquals(11000, r.valorCobrado());
    }

    @Test
    void ct2_statusDePedidoInexistente() {
        when(pedidoRepo.recuperaPorId(99)).thenReturn(null);
        assertNull(statusUC.run(99));
    }

    @Test
    void ct3_cancelaPedidoAprovado() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.APROVADO));
        StatusPedidoResponse r = cancelarUC.run(42);
        assertEquals(Pedido.Status.CANCELADO, r.status());
        verify(pedidoRepo).atualizaStatus(42, Pedido.Status.CANCELADO);
        verify(estoqueRepo).devolveEstoque(Map.of(1L, 2, 2L, 2));
    }

    @Test
    void ct4_naoCancelaPedidoPago() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.PAGO));
        assertThrows(IllegalStateException.class, () -> cancelarUC.run(42));
        verify(pedidoRepo, never()).atualizaStatus(anyLong(), any());
        verify(estoqueRepo, never()).devolveEstoque(any());
    }

    @Test
    void ct5_naoCancelaDuasVezes() {
        when(pedidoRepo.recuperaPorId(42)).thenReturn(pedidoCom(Pedido.Status.CANCELADO));
        assertThrows(IllegalStateException.class, () -> cancelarUC.run(42));
    }

    @Test
    void ct6_cancelaPedidoInexistente() {
        when(pedidoRepo.recuperaPorId(99)).thenReturn(null);
        assertNull(cancelarUC.run(99));
        verify(pedidoRepo, never()).atualizaStatus(anyLong(), any());
    }
}

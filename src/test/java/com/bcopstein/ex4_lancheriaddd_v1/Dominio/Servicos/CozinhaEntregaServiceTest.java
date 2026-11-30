package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Ingrediente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.MudancaStatus;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Produto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Receita;

/*
 * Driver de teste UNITARIO da cozinha e do setor de entregas simulados (parte do UC9).
 * Repositorio substituido por mock; tempos reduzidos para 50 ms para o teste ser rapido.
 *
 * Casos de teste:
 * CT1 - Um pedido PAGO chega na cozinha -> passa, nesta ordem, por AGUARDANDO, PREPARACAO,
 *       PRONTO, TRANSPORTE e ENTREGUE; cada mudanca e gravada no repositorio e fica no
 *       historico do pedido com data/hora em ordem nao decrescente.
 * CT2 - Dois pedidos chegam juntos -> a cozinha prepara um de cada vez (o segundo so entra
 *       em PREPARACAO depois que o primeiro fica PRONTO) e os dois terminam ENTREGUE.
 */
class CozinhaEntregaServiceTest {
    private static final long TEMPO = 50;
    private static final long ESPERA = 5000;

    private PedidoRepository pedidoRepo;
    private EntregaService entrega;
    private CozinhaService cozinha;

    @BeforeEach
    void setUp() {
        pedidoRepo = mock(PedidoRepository.class);
        entrega = new EntregaService(pedidoRepo, TEMPO, TEMPO);
        cozinha = new CozinhaService(pedidoRepo, entrega, TEMPO, TEMPO);
    }

    @AfterEach
    void tearDown() {
        cozinha.encerra();
        entrega.encerra();
    }

    private Pedido pedidoPago(long id) {
        Cliente cliente = new Cliente("9001", "Huguinho", "5199", "Rua das Flores, 100", "h@email.com");
        Receita receita = new Receita(1, "Receita A", List.of(new Ingrediente(1, "Disco")));
        Produto produto = new Produto(1, "Pizza A", receita, 5000);
        Pedido p = new Pedido(id, cliente, "Rua das Flores, 100", LocalDateTime.now(), null,
                List.of(new ItemPedido(produto, 1)), Pedido.Status.APROVADO, 5000, 0, 500, 5500);
        p.pagar(LocalDateTime.now());
        return p;
    }

    @Test
    void ct1_pedidoPercorreTodosOsEstados() {
        Pedido pedido = pedidoPago(42);
        cozinha.chegadaDePedido(pedido);

        verify(pedidoRepo, timeout(ESPERA)).registraMudancaStatus(eq(42L), eq(Pedido.Status.ENTREGUE), any());
        InOrder ordem = inOrder(pedidoRepo);
        for (Pedido.Status s : List.of(Pedido.Status.AGUARDANDO, Pedido.Status.PREPARACAO, Pedido.Status.PRONTO,
                Pedido.Status.TRANSPORTE, Pedido.Status.ENTREGUE)) {
            ordem.verify(pedidoRepo).registraMudancaStatus(eq(42L), eq(s), any());
        }

        assertEquals(Pedido.Status.ENTREGUE, pedido.getStatus());
        List<MudancaStatus> h = pedido.getHistorico();
        assertEquals(List.of(Pedido.Status.PAGO, Pedido.Status.AGUARDANDO, Pedido.Status.PREPARACAO,
                Pedido.Status.PRONTO, Pedido.Status.TRANSPORTE, Pedido.Status.ENTREGUE),
                h.stream().map(MudancaStatus::status).toList());
        for (int i = 1; i < h.size(); i++) {
            assertFalse(h.get(i).dataHora().isBefore(h.get(i - 1).dataHora()));
        }
    }

    @Test
    void ct2_cozinhaPreparaUmPedidoDeCadaVez() {
        Pedido p1 = pedidoPago(1);
        Pedido p2 = pedidoPago(2);
        cozinha.chegadaDePedido(p1);
        cozinha.chegadaDePedido(p2);

        verify(pedidoRepo, timeout(ESPERA)).registraMudancaStatus(eq(1L), eq(Pedido.Status.ENTREGUE), any());
        verify(pedidoRepo, timeout(ESPERA)).registraMudancaStatus(eq(2L), eq(Pedido.Status.ENTREGUE), any());

        assertTrue(p1.dataHoraDoStatus(Pedido.Status.PRONTO)
                .compareTo(p2.dataHoraDoStatus(Pedido.Status.PREPARACAO)) <= 0,
                "o pedido 2 so pode entrar em preparacao depois que o pedido 1 ficou pronto");
        assertEquals(Pedido.Status.ENTREGUE, p1.getStatus());
        assertEquals(Pedido.Status.ENTREGUE, p2.getStatus());
    }
}

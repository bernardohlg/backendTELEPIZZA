package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PedidoEntregueResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Ingrediente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.MudancaStatus;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Produto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Receita;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.DescontosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.EstoqueService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.ImpostosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

/*
 * Driver de teste UNITARIO do caso de uso UC10 (Listar os pedidos entregues entre duas datas).
 * Repositorio substituido por mock (Mockito).
 *
 * Cenario base: pedido 1 (cliente 9001) entregue em 10/11/2026 14:30 e
 *               pedido 2 (cliente 9002) entregue em 12/11/2026 20:00.
 *
 * Casos de teste:
 * CT1 - Intervalo 10/11 a 12/11 -> o repositorio e consultado de 10/11 00:00 ate 13/11 00:00
 *       (data final inclusive) e os dois pedidos voltam com a data/hora de entrega.
 * CT2 - Mesmo intervalo filtrando pelo cliente 9002 -> so o pedido 2.
 * CT3 - Nenhum pedido entregue no intervalo -> lista vazia.
 * CT4 - Data inicial depois da final -> IllegalArgumentException e o repositorio nao e consultado.
 * CT5 - Mesma data inicial e final -> consulta o dia inteiro (00:00 ate 00:00 do dia seguinte).
 */
class ListarPedidosEntreguesUCTest {
    private PedidoRepository pedidoRepo;
    private ListarPedidosEntreguesUC listarUC;

    @BeforeEach
    void setUp() {
        pedidoRepo = mock(PedidoRepository.class);
        PedidoService pedidoService = new PedidoService(mock(EstoqueService.class), mock(ImpostosService.class),
                mock(DescontosService.class), pedidoRepo, mock(ProdutosRepository.class));
        listarUC = new ListarPedidosEntreguesUC(pedidoService);
    }

    private Pedido entregue(long id, String cpf, LocalDateTime entrega) {
        Cliente cliente = new Cliente(cpf, "Cliente " + cpf, "5199", "Rua " + cpf, cpf + "@email.com");
        Receita receita = new Receita(1, "Receita A", List.of(new Ingrediente(1, "Disco")));
        Produto produto = new Produto(1, "Pizza A", receita, 5000);
        LocalDateTime pagamento = entrega.minusMinutes(40);
        Pedido p = new Pedido(id, cliente, "Rua " + cpf, pagamento.minusMinutes(5), pagamento,
                List.of(new ItemPedido(produto, 1)), Pedido.Status.ENTREGUE, 5000, 0, 500, 5500);
        p.defineHistorico(List.of(
                new MudancaStatus(Pedido.Status.PAGO, pagamento),
                new MudancaStatus(Pedido.Status.TRANSPORTE, entrega.minusMinutes(20)),
                new MudancaStatus(Pedido.Status.ENTREGUE, entrega)));
        return p;
    }

    private final LocalDateTime entrega1 = LocalDateTime.of(2026, 11, 10, 14, 30);
    private final LocalDateTime entrega2 = LocalDateTime.of(2026, 11, 12, 20, 0);

    @Test
    void ct1_listaEntreguesNoIntervalo() {
        when(pedidoRepo.recuperaEntreguesEntre(LocalDateTime.of(2026, 11, 10, 0, 0), LocalDateTime.of(2026, 11, 13, 0, 0)))
                .thenReturn(List.of(entregue(1, "9001", entrega1), entregue(2, "9002", entrega2)));

        List<PedidoEntregueResponse> r = listarUC.run(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12), null);

        assertEquals(2, r.size());
        assertEquals(1, r.get(0).id());
        assertEquals(entrega1, r.get(0).dataHoraEntrega());
        assertEquals(entrega1.minusMinutes(40), r.get(0).dataHoraPagamento());
        assertEquals(2, r.get(1).id());
        assertEquals("9002", r.get(1).cpfCliente());
        assertEquals(5500, r.get(1).valorCobrado());
    }

    @Test
    void ct2_filtraPorCliente() {
        when(pedidoRepo.recuperaEntreguesEntre(any(), any()))
                .thenReturn(List.of(entregue(1, "9001", entrega1), entregue(2, "9002", entrega2)));

        List<PedidoEntregueResponse> r = listarUC.run(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 12), "9002");

        assertEquals(1, r.size());
        assertEquals(2, r.get(0).id());
    }

    @Test
    void ct3_intervaloSemEntregas() {
        when(pedidoRepo.recuperaEntreguesEntre(any(), any())).thenReturn(List.of());
        assertTrue(listarUC.run(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null).isEmpty());
    }

    @Test
    void ct4_datasInvertidas() {
        assertThrows(IllegalArgumentException.class,
                () -> listarUC.run(LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 10), null));
        verify(pedidoRepo, never()).recuperaEntreguesEntre(any(), any());
    }

    @Test
    void ct5_mesmoDiaConsultaODiaInteiro() {
        when(pedidoRepo.recuperaEntreguesEntre(any(), any())).thenReturn(List.of());
        listarUC.run(LocalDate.of(2026, 11, 10), LocalDate.of(2026, 11, 10), null);
        verify(pedidoRepo).recuperaEntreguesEntre(LocalDateTime.of(2026, 11, 10, 0, 0),
                LocalDateTime.of(2026, 11, 11, 0, 0));
    }
}

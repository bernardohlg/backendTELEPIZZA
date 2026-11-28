package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.SubmeterPedidoRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.SubmeterPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.EstoqueRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Ingrediente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Produto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Receita;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.DescontosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.EstoqueService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.ImpostosService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Impostos.ImpostoUnico10;

/*
 * Driver de teste UNITARIO do caso de uso "Submeter Pedido Para Aprovacao" (UC6).
 * Os repositorios sao substituidos por mocks (Mockito), sem banco de dados.
 *
 * Cenario base: produto "Pizza A" (R$ 50,00 = 5000 centavos), receita com os
 * ingredientes 1 e 2. Imposto = LEI-10001 (10%).
 *
 * Casos de teste:
 * CT1 - Estoque suficiente, sem desconto: 2 x Pizza A
 *       -> aprovado, status APROVADO, valor 10000, desconto 0, imposto 1000, total 11000,
 *          pedido salvo e estoque baixado.
 * CT2 - Estoque suficiente, com desconto de 7% (o servico de descontos devolve 700):
 *       -> total = 10000 - 700 + 1000 = 10300.
 * CT3 - Estoque insuficiente (so 1 porcao do ingrediente 2, pedido de 2 pizzas)
 *       -> negado, status NOVO, Pizza A na lista de indisponiveis, produto marcado
 *          como indisponivel, pedido NAO salvo e estoque NAO baixado.
 * CT4 - Cliente inexistente -> IllegalArgumentException.
 * CT5 - Produto inexistente -> IllegalArgumentException.
 * CT6 - Quantidade zero ou negativa -> IllegalArgumentException.
 * CT7 - Pedido sem itens -> IllegalArgumentException.
 * CT8 - Endereco de entrega em branco -> usa o endereco do cadastro do cliente.
 */
class SubmeterPedidoUCTest {
    private ClientesRepository clientesRepo;
    private ProdutosRepository produtosRepo;
    private EstoqueRepository estoqueRepo;
    private PedidoRepository pedidoRepo;
    private DescontosService descontosService;
    private SubmeterPedidoUC uc;
    private Map<Long, Integer> estoque;

    @BeforeEach
    void setUp() {
        clientesRepo = mock(ClientesRepository.class);
        produtosRepo = mock(ProdutosRepository.class);
        estoqueRepo = mock(EstoqueRepository.class);
        pedidoRepo = mock(PedidoRepository.class);
        descontosService = mock(DescontosService.class);

        Cliente cliente = new Cliente("9001", "Huguinho", "5199", "Rua das Flores, 100", "h@email.com");
        when(clientesRepo.recuperaPorCpf("9001")).thenReturn(cliente);

        Receita receita = new Receita(1, "Receita A",
                List.of(new Ingrediente(1, "Disco"), new Ingrediente(2, "Queijo")));
        when(produtosRepo.recuperaProdutoPorid(1L)).thenReturn(new Produto(1, "Pizza A", receita, 5000));

        estoque = new HashMap<>(Map.of(1L, 10, 2L, 10));
        when(estoqueRepo.recuperaEstoque()).thenAnswer(inv -> estoque);
        when(pedidoRepo.salva(any())).thenReturn(42L);
        when(descontosService.calculaDesconto(anyDouble(), anyInt())).thenReturn(0.0);

        EstoqueService estoqueService = new EstoqueService(estoqueRepo);
        ImpostosService impostosService = new ImpostosService(List.of(new ImpostoUnico10()), ImpostoUnico10.LEI);
        PedidoService pedidoService = new PedidoService(estoqueService, impostosService, descontosService,
                pedidoRepo, produtosRepo);
        uc = new SubmeterPedidoUC(pedidoService, clientesRepo, produtosRepo);
    }

    private SubmeterPedidoRequest pedido(int qtd) {
        return new SubmeterPedidoRequest("9001", "Av. Teste, 1", List.of(new SubmeterPedidoRequest.Item(1, qtd)));
    }

    @Test
    void ct1_aprovaSemDesconto() {
        SubmeterPedidoResponse r = uc.run(pedido(2));
        assertTrue(r.aprovado());
        assertEquals(Pedido.Status.APROVADO, r.pedido().getStatus());
        assertEquals(42L, r.pedido().getId());
        assertEquals(10000, r.pedido().getValor());
        assertEquals(0, r.pedido().getDesconto());
        assertEquals(1000, r.pedido().getImpostos());
        assertEquals(11000, r.pedido().getValorCobrado());
        verify(pedidoRepo).salva(any());
        verify(estoqueRepo).baixaEstoque(Map.of(1L, 2, 2L, 2));
    }

    @Test
    void ct2_aprovaComDesconto() {
        when(descontosService.calculaDesconto(anyDouble(), anyInt())).thenReturn(700.0);
        SubmeterPedidoResponse r = uc.run(pedido(2));
        assertTrue(r.aprovado());
        assertEquals(700, r.pedido().getDesconto());
        assertEquals(10300, r.pedido().getValorCobrado());
    }

    @Test
    void ct3_negaPorFaltaDeIngrediente() {
        estoque.put(2L, 1);
        SubmeterPedidoResponse r = uc.run(pedido(2));
        assertFalse(r.aprovado());
        assertEquals(Pedido.Status.NOVO, r.pedido().getStatus());
        assertEquals(1, r.itensIndisponiveis().size());
        assertEquals(1L, r.itensIndisponiveis().get(0).getItem().getId());
        verify(produtosRepo).marcaIndisponivel(1L);
        verify(pedidoRepo, never()).salva(any());
        verify(estoqueRepo, never()).baixaEstoque(any());
    }

    @Test
    void ct4_clienteInexistente() {
        SubmeterPedidoRequest req = new SubmeterPedidoRequest("0000", null,
                List.of(new SubmeterPedidoRequest.Item(1, 1)));
        assertThrows(IllegalArgumentException.class, () -> uc.run(req));
    }

    @Test
    void ct5_produtoInexistente() {
        SubmeterPedidoRequest req = new SubmeterPedidoRequest("9001", null,
                List.of(new SubmeterPedidoRequest.Item(99, 1)));
        assertThrows(IllegalArgumentException.class, () -> uc.run(req));
    }

    @Test
    void ct6_quantidadeInvalida() {
        assertThrows(IllegalArgumentException.class, () -> uc.run(pedido(0)));
        assertThrows(IllegalArgumentException.class, () -> uc.run(pedido(-1)));
    }

    @Test
    void ct7_pedidoSemItens() {
        assertThrows(IllegalArgumentException.class,
                () -> uc.run(new SubmeterPedidoRequest("9001", null, List.of())));
    }

    @Test
    void ct8_usaEnderecoDoCadastro() {
        SubmeterPedidoRequest req = new SubmeterPedidoRequest("9001", "  ",
                List.of(new SubmeterPedidoRequest.Item(1, 1)));
        assertEquals("Rua das Flores, 100", uc.run(req).pedido().getEnderecoEntrega());
    }
}

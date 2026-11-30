package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

@Service
public class PedidoService {
    public record ResultadoAprovacao(Pedido pedido, boolean aprovado, List<ItemPedido> itensIndisponiveis) {}

    private final EstoqueService estoqueService;
    private final ImpostosService impostosService;
    private final DescontosService descontosService;
    private final PedidoRepository pedidoRepository;
    private final ProdutosRepository produtosRepository;

    public PedidoService(EstoqueService estoqueService, ImpostosService impostosService,
            DescontosService descontosService, PedidoRepository pedidoRepository,
            ProdutosRepository produtosRepository) {
        this.estoqueService = estoqueService;
        this.impostosService = impostosService;
        this.descontosService = descontosService;
        this.pedidoRepository = pedidoRepository;
        this.produtosRepository = produtosRepository;
    }

    // UC6: verifica estoque, calcula valores e aprova (ou nega) o pedido
    public ResultadoAprovacao submeteParaAprovacao(Pedido pedido) {
        pedido.setStatus(Pedido.Status.NOVO);

        List<ItemPedido> semEstoque = estoqueService.itensSemEstoque(pedido.getItens());
        if (!semEstoque.isEmpty()) {
            // os produtos ficam indisponiveis ate chegar mais ingrediente
            semEstoque.forEach(i -> produtosRepository.marcaIndisponivel(i.getItem().getId()));
            return new ResultadoAprovacao(pedido, false, semEstoque);
        }

        calculaValores(pedido);
        pedido.setStatus(Pedido.Status.APROVADO);
        estoqueService.baixaEstoque(pedido.getItens()); // reserva os ingredientes
        long id = pedidoRepository.salva(pedido);
        pedido.setId(id);
        return new ResultadoAprovacao(pedido, true, List.of());
    }

    // custo final = (itens - desconto) + imposto   (valores em centavos)
    public void calculaValores(Pedido pedido) {
        double valorItens = pedido.getItens().stream()
                .mapToDouble(i -> (double) i.getItem().getPreco() * i.getQuantidade())
                .sum();
        int pedidosRecentes = pedidoRepository.quantidadePedidosDesde(
                pedido.getCliente().getCpf(), LocalDateTime.now().minusDays(20));
        double desconto = Math.round(descontosService.calculaDesconto(valorItens, pedidosRecentes));
        double imposto = Math.round(impostosService.calculaImposto(valorItens));
        double valorFinal = valorItens - desconto + imposto;
        pedido.defineValores(valorItens, desconto, imposto, valorFinal);
    }

    // UC7: recupera o pedido (null se nao existir)
    public Pedido recuperaPedido(long id) {
        return pedidoRepository.recuperaPorId(id);
    }

    // UC8: cancela um pedido APROVADO (ainda nao pago) e devolve os ingredientes ao estoque.
    // Lanca IllegalStateException se o pedido ja estiver em outro status.
    public Pedido cancelaPedido(Pedido pedido) {
        pedido.cancelar();
        pedidoRepository.atualizaStatus(pedido.getId(), pedido.getStatus());
        estoqueService.devolveEstoque(pedido.getItens());
        return pedido;
    }

    // UC10: pedidos entregues entre duas datas (inclusive). Se cpfCliente for informado,
    // so os pedidos daquele cliente. Lanca IllegalArgumentException se inicio > fim.
    public List<Pedido> pedidosEntreguesEntre(LocalDate inicio, LocalDate fim, String cpfCliente) {
        if (inicio == null || fim == null)
            throw new IllegalArgumentException("Informe a data inicial e a data final");
        if (inicio.isAfter(fim))
            throw new IllegalArgumentException("Data inicial " + inicio + " e posterior a data final " + fim);
        List<Pedido> entregues = pedidoRepository.recuperaEntreguesEntre(
                inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay());
        if (cpfCliente == null || cpfCliente.isBlank())
            return entregues;
        return entregues.stream()
                .filter(p -> p.getCliente() != null && cpfCliente.equals(p.getCliente().getCpf()))
                .toList();
    }
}

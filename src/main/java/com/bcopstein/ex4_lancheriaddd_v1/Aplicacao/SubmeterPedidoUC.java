package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.SubmeterPedidoRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.SubmeterPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Produto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.PedidoService;

// UC6: cliente submete um pedido (lista de itens) para aprovacao.
// Retorna o pedido aprovado com o preco calculado ou negado por falta de ingredientes.
@Component
public class SubmeterPedidoUC {
    private final PedidoService pedidoService;
    private final ClientesRepository clientesRepository;
    private final ProdutosRepository produtosRepository;

    public SubmeterPedidoUC(PedidoService pedidoService, ClientesRepository clientesRepository,
            ProdutosRepository produtosRepository) {
        this.pedidoService = pedidoService;
        this.clientesRepository = clientesRepository;
        this.produtosRepository = produtosRepository;
    }

    // Lanca IllegalArgumentException se o pedido for invalido (cliente/produto inexistente, etc.)
    public SubmeterPedidoResponse run(SubmeterPedidoRequest request) {
        if (request == null || request.itens() == null || request.itens().isEmpty())
            throw new IllegalArgumentException("Pedido sem itens");

        Cliente cliente = clientesRepository.recuperaPorCpf(request.cpfCliente());
        if (cliente == null)
            throw new IllegalArgumentException("Cliente nao encontrado: " + request.cpfCliente());

        List<ItemPedido> itens = new ArrayList<>();
        for (SubmeterPedidoRequest.Item it : request.itens()) {
            if (it.quantidade() <= 0)
                throw new IllegalArgumentException("Quantidade invalida para o produto " + it.produtoId());
            Produto produto = produtosRepository.recuperaProdutoPorid(it.produtoId());
            if (produto == null)
                throw new IllegalArgumentException("Produto nao encontrado: " + it.produtoId());
            itens.add(new ItemPedido(produto, it.quantidade()));
        }

        String endereco = (request.enderecoEntrega() == null || request.enderecoEntrega().isBlank())
                ? cliente.getEndereco()
                : request.enderecoEntrega();

        Pedido pedido = new Pedido(cliente, endereco, itens);
        PedidoService.ResultadoAprovacao resultado = pedidoService.submeteParaAprovacao(pedido);
        return new SubmeterPedidoResponse(resultado.pedido(), resultado.aprovado(), resultado.itensIndisponiveis());
    }
}

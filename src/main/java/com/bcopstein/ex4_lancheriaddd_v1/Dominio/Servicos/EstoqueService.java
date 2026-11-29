package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.EstoqueRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Ingrediente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;

@Service
public class EstoqueService {
    private final EstoqueRepository estoqueRepository;

    public EstoqueService(EstoqueRepository estoqueRepository) {
        this.estoqueRepository = estoqueRepository;
    }

    // Quantas porcoes de cada ingrediente o pedido consome (1 porcao por ingrediente da receita)
    public Map<Long, Integer> calculaConsumo(List<ItemPedido> itens) {
        Map<Long, Integer> consumo = new HashMap<>();
        for (ItemPedido item : itens) {
            for (Ingrediente ing : item.getItem().getReceita().getIngredientes()) {
                consumo.merge(ing.getId(), item.getQuantidade(), Integer::sum);
            }
        }
        return consumo;
    }

    // Devolve os itens que NAO podem ser atendidos (lista vazia = tudo ok)
    public List<ItemPedido> itensSemEstoque(List<ItemPedido> itens) {
        Map<Long, Integer> estoque = estoqueRepository.recuperaEstoque();
        Map<Long, Integer> consumo = calculaConsumo(itens);
        return itens.stream()
                .filter(item -> item.getItem().getReceita().getIngredientes().stream()
                        .anyMatch(ing -> consumo.get(ing.getId()) > estoque.getOrDefault(ing.getId(), 0)))
                .toList();
    }

    public void baixaEstoque(List<ItemPedido> itens) {
        estoqueRepository.baixaEstoque(calculaConsumo(itens));
    }

    // UC8: pedido cancelado -> os ingredientes reservados voltam para o estoque
    public void devolveEstoque(List<ItemPedido> itens) {
        estoqueRepository.devolveEstoque(calculaConsumo(itens));
    }
}

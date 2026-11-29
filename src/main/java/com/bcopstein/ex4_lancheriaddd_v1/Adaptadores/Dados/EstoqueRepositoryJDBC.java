package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Dados;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.EstoqueRepository;

@Repository
public class EstoqueRepositoryJDBC implements EstoqueRepository {
    private JdbcTemplate jdbcTemplate;

    @Autowired
    public EstoqueRepositoryJDBC(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Map<Long, Integer> recuperaEstoque() {
        Map<Long, Integer> estoque = new HashMap<>();
        String sql = "SELECT ingrediente_id, quantidade FROM itensEstoque";
        jdbcTemplate.query(sql, rs -> {
            estoque.merge(rs.getLong("ingrediente_id"), rs.getInt("quantidade"), Integer::sum);
        });
        return estoque;
    }

    @Override
    public void baixaEstoque(Map<Long, Integer> consumo) {
        String sql = "UPDATE itensEstoque SET quantidade = quantidade - ? WHERE ingrediente_id = ?";
        consumo.forEach((ingredienteId, qtd) -> jdbcTemplate.update(sql, qtd, ingredienteId));
    }

    @Override
    public void devolveEstoque(Map<Long, Integer> consumo) {
        String sql = "UPDATE itensEstoque SET quantidade = quantidade + ? WHERE ingrediente_id = ?";
        consumo.forEach((ingredienteId, qtd) -> jdbcTemplate.update(sql, qtd, ingredienteId));
    }
}

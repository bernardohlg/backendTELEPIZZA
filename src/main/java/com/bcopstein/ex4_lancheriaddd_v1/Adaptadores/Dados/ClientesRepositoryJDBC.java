package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Dados;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;

@Repository
public class ClientesRepositoryJDBC implements ClientesRepository {
    private static final String COLUNAS = "cpf, nome, celular, endereco, email, senha";

    private final JdbcTemplate jdbcTemplate;

    private final RowMapper<Cliente> mapper = (rs, rowNum) -> new Cliente(
            rs.getString("cpf"),
            rs.getString("nome"),
            rs.getString("celular"),
            rs.getString("endereco"),
            rs.getString("email"),
            rs.getString("senha"));

    public ClientesRepositoryJDBC(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Cliente recuperaPorCpf(String cpf) {
        List<Cliente> clientes = jdbcTemplate.query(
                "SELECT " + COLUNAS + " FROM clientes WHERE cpf = ?", mapper, cpf);
        return clientes.isEmpty() ? null : clientes.getFirst();
    }

    @Override
    public Cliente recuperaPorEmail(String email) {
        List<Cliente> clientes = jdbcTemplate.query(
                "SELECT " + COLUNAS + " FROM clientes WHERE email = ?", mapper, email);
        return clientes.isEmpty() ? null : clientes.getFirst();
    }

    @Override
    public void salva(Cliente c) {
        jdbcTemplate.update(
                "INSERT INTO clientes (" + COLUNAS + ") VALUES (?, ?, ?, ?, ?, ?)",
                c.getCpf(), c.getNome(), c.getCelular(), c.getEndereco(), c.getEmail(), c.getSenha());
    }
}

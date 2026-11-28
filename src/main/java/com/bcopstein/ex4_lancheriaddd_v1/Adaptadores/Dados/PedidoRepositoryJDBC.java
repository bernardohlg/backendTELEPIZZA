package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Dados;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

@Repository
public class PedidoRepositoryJDBC implements PedidoRepository {
    private final JdbcTemplate jdbcTemplate;

    public PedidoRepositoryJDBC(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public long salva(Pedido pedido) {
        String sql = "INSERT INTO pedidos (cliente_cpf, endereco_entrega, data_hora_criacao, status, "
                + "valor, desconto, impostos, valor_cobrado) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, pedido.getCliente().getCpf());
            ps.setString(2, pedido.getEnderecoEntrega());
            ps.setTimestamp(3, Timestamp.valueOf(pedido.getDataHoraCriacao()));
            ps.setString(4, pedido.getStatus().name());
            ps.setDouble(5, pedido.getValor());
            ps.setDouble(6, pedido.getDesconto());
            ps.setDouble(7, pedido.getImpostos());
            ps.setDouble(8, pedido.getValorCobrado());
            return ps;
        }, keyHolder);
        long id = keyHolder.getKey().longValue();

        for (ItemPedido item : pedido.getItens()) {
            jdbcTemplate.update("INSERT INTO itens_pedido (pedido_id, produto_id, quantidade) VALUES (?, ?, ?)",
                    id, item.getItem().getId(), item.getQuantidade());
        }
        return id;
    }

    @Override
    public int quantidadePedidosDesde(String cpfCliente, LocalDateTime desde) {
        Integer qtd = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM pedidos WHERE cliente_cpf = ? AND data_hora_criacao >= ?",
                Integer.class, cpfCliente, Timestamp.valueOf(desde));
        return qtd == null ? 0 : qtd;
    }
}

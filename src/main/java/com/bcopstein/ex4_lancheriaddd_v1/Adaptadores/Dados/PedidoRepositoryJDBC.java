package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Dados;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ProdutosRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.ItemPedido;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.MudancaStatus;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

@Repository
public class PedidoRepositoryJDBC implements PedidoRepository {
    private final JdbcTemplate jdbcTemplate;
    private final ClientesRepository clientesRepository;
    private final ProdutosRepository produtosRepository;

    public PedidoRepositoryJDBC(JdbcTemplate jdbcTemplate, ClientesRepository clientesRepository,
            ProdutosRepository produtosRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.clientesRepository = clientesRepository;
        this.produtosRepository = produtosRepository;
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
                "SELECT COUNT(*) FROM pedidos WHERE cliente_cpf = ? AND data_hora_criacao >= ? "
                + "AND status <> 'CANCELADO'",
                Integer.class, cpfCliente, Timestamp.valueOf(desde));
        return qtd == null ? 0 : qtd;
    }

    @Override
    public Pedido recuperaPorId(long id) {
        String sql = "SELECT id, cliente_cpf, endereco_entrega, data_hora_criacao, data_hora_pagamento, status, "
                + "valor, desconto, impostos, valor_cobrado FROM pedidos WHERE id = ?";
        List<Pedido> pedidos = jdbcTemplate.query(sql, (rs, rowNum) -> {
            Cliente cliente = clientesRepository.recuperaPorCpf(rs.getString("cliente_cpf"));
            Timestamp pagamento = rs.getTimestamp("data_hora_pagamento");
            Pedido pedido = new Pedido(
                    rs.getLong("id"),
                    cliente,
                    rs.getString("endereco_entrega"),
                    rs.getTimestamp("data_hora_criacao").toLocalDateTime(),
                    pagamento == null ? null : pagamento.toLocalDateTime(),
                    recuperaItens(rs.getLong("id")),
                    Pedido.Status.valueOf(rs.getString("status")),
                    rs.getDouble("valor"),
                    rs.getDouble("desconto"),
                    rs.getDouble("impostos"),
                    rs.getDouble("valor_cobrado"));
            pedido.defineHistorico(recuperaHistorico(pedido.getId()));
            return pedido;
        }, id);
        return pedidos.isEmpty() ? null : pedidos.getFirst();
    }

    private List<ItemPedido> recuperaItens(long pedidoId) {
        return jdbcTemplate.query(
                "SELECT produto_id, quantidade FROM itens_pedido WHERE pedido_id = ?",
                (rs, rowNum) -> new ItemPedido(
                        produtosRepository.recuperaProdutoPorid(rs.getLong("produto_id")),
                        rs.getInt("quantidade")),
                pedidoId);
    }

    @Override
    public void atualizaStatus(long id, Pedido.Status status) {
        jdbcTemplate.update("UPDATE pedidos SET status = ? WHERE id = ?", status.name(), id);
    }

    // UC9: status atual + linha no historico (estado + data/hora)
    @Override
    @Transactional
    public void registraMudancaStatus(long id, Pedido.Status status, LocalDateTime dataHora) {
        atualizaStatus(id, status);
        jdbcTemplate.update("INSERT INTO pedido_status_historico (pedido_id, status, data_hora) VALUES (?, ?, ?)",
                id, status.name(), Timestamp.valueOf(dataHora));
    }

    @Override
    @Transactional
    public void registraPagamento(long id, LocalDateTime dataHora) {
        jdbcTemplate.update("UPDATE pedidos SET data_hora_pagamento = ? WHERE id = ?", Timestamp.valueOf(dataHora), id);
        registraMudancaStatus(id, Pedido.Status.PAGO, dataHora);
    }

    // UC10: pedidos cuja mudanca para ENTREGUE ocorreu no intervalo [inicio, fim)
    @Override
    public List<Pedido> recuperaEntreguesEntre(LocalDateTime inicio, LocalDateTime fim) {
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT h.pedido_id FROM pedido_status_historico h "
                + "WHERE h.status = 'ENTREGUE' AND h.data_hora >= ? AND h.data_hora < ? "
                + "ORDER BY h.data_hora, h.pedido_id",
                Long.class, Timestamp.valueOf(inicio), Timestamp.valueOf(fim));
        return ids.stream().map(this::recuperaPorId).toList();
    }

    private List<MudancaStatus> recuperaHistorico(long pedidoId) {
        return jdbcTemplate.query(
                "SELECT status, data_hora FROM pedido_status_historico WHERE pedido_id = ? ORDER BY data_hora, id",
                (rs, rowNum) -> new MudancaStatus(
                        Pedido.Status.valueOf(rs.getString("status")),
                        rs.getTimestamp("data_hora").toLocalDateTime()),
                pedidoId);
    }
}

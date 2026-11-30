package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/*
 * Driver de teste de INTEGRACAO dos casos de uso UC9 e UC10 (sobe o Spring inteiro com o banco H2
 * do data.sql). Os tempos da cozinha e da entrega simuladas foram reduzidos para 50 ms.
 *
 * UC9 - Pagar pedido (PUT /pedidos/{id}/pagar):
 * CI1 - Paga um pedido APROVADO -> HTTP 200, status PAGO, dataHoraPagamento preenchida e
 *       mensagem com o numero do pedido.
 * CI2 - Depois do pagamento o pedido segue sozinho ate ENTREGUE (consultado pelo UC7) e o banco
 *       tem o historico PAGO, AGUARDANDO, PREPARACAO, PRONTO, TRANSPORTE, ENTREGUE, cada um com data/hora.
 * CI3 - Paga o mesmo pedido de novo -> HTTP 409 com mensagem de erro.
 * CI4 - Pedido pago nao pode mais ser cancelado (UC8) -> HTTP 409.
 * CI5 - Pedido cancelado nao pode ser pago -> HTTP 409.
 * CI6 - Pedido inexistente (id 9999) -> HTTP 404.
 *
 * UC10 - Listar pedidos entregues (GET /pedidos/entregues?inicio=...&fim=...):
 * CI7 - Pedido entregue hoje aparece na lista de hoje com a data/hora de entrega;
 *       filtrando por outro cliente (9001) ele nao aparece.
 * CI8 - Intervalo sem entregas (janeiro de 2000) -> HTTP 200 e lista vazia.
 * CI9 - Data inicial depois da final -> HTTP 400 com mensagem de erro.
 * CI10 - Data em formato invalido -> HTTP 400 com mensagem de erro.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1",
        "cozinha.tempo-preparo-ms=50", "cozinha.intervalo-entre-pedidos-ms=50",
        "entrega.tempo-atribuicao-ms=50", "entrega.tempo-transporte-ms=50" })
@AutoConfigureMockMvc
class PagamentoEEntregaControllerTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    // Submete um pedido aprovado do cliente 9002 e devolve o numero (id) gerado
    private long submeteAprovado() throws Exception {
        String json = mvc.perform(post("/pedidos/submeter").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"cpfCliente":"9002","enderecoEntrega":"Av. Central, 200",
                             "itens":[{"produtoId":2,"quantidade":1}]}
                            """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private String statusAtual(long id) throws Exception {
        String json = mvc.perform(get("/pedidos/" + id + "/status")).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.status");
    }

    // Espera a cozinha e a entrega simuladas terminarem (no maximo 10 s)
    private void esperaEntregue(long id) throws Exception {
        long limite = System.currentTimeMillis() + 10_000;
        while (!"ENTREGUE".equals(statusAtual(id))) {
            assertTrue(System.currentTimeMillis() < limite, "pedido " + id + " nao chegou a ENTREGUE");
            Thread.sleep(50);
        }
    }

    @Test
    void ci1_ci2_ci3_pagaEPedidoSegueAteEntregue() throws Exception {
        long id = submeteAprovado();

        mvc.perform(put("/pedidos/" + id + "/pagar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("PAGO"))
                .andExpect(jsonPath("$.dataHoraPagamento").isNotEmpty())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString(String.valueOf(id))));

        esperaEntregue(id);
        List<String> historico = jdbc.queryForList(
                "SELECT status FROM pedido_status_historico WHERE pedido_id = ? ORDER BY data_hora, id",
                String.class, id);
        assertEquals(List.of("PAGO", "AGUARDANDO", "PREPARACAO", "PRONTO", "TRANSPORTE", "ENTREGUE"), historico);
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM pedido_status_historico WHERE pedido_id = ? AND data_hora IS NULL",
                Integer.class, id));
        assertNotNull(jdbc.queryForObject("SELECT data_hora_pagamento FROM pedidos WHERE id = ?",
                java.sql.Timestamp.class, id));

        mvc.perform(put("/pedidos/" + id + "/pagar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void ci4_pedidoPagoNaoPodeSerCancelado() throws Exception {
        long id = submeteAprovado();
        mvc.perform(put("/pedidos/" + id + "/pagar")).andExpect(status().isOk());
        mvc.perform(put("/pedidos/" + id + "/cancelar")).andExpect(status().isConflict());
    }

    @Test
    void ci5_pedidoCanceladoNaoPodeSerPago() throws Exception {
        long id = submeteAprovado();
        mvc.perform(put("/pedidos/" + id + "/cancelar")).andExpect(status().isOk());
        mvc.perform(put("/pedidos/" + id + "/pagar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void ci6_pagaPedidoInexistente() throws Exception {
        mvc.perform(put("/pedidos/9999/pagar")).andExpect(status().isNotFound());
    }

    @Test
    void ci7_listaPedidoEntregueHoje() throws Exception {
        long id = submeteAprovado();
        mvc.perform(put("/pedidos/" + id + "/pagar")).andExpect(status().isOk());
        esperaEntregue(id);

        String hoje = LocalDate.now().toString();
        String json = mvc.perform(get("/pedidos/entregues").param("inicio", hoje).param("fim", hoje))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(json, "$[*].id");
        assertTrue(ids.stream().anyMatch(n -> n.longValue() == id));
        List<String> entregas = JsonPath.read(json, "$[?(@.id == " + id + ")].dataHoraEntrega");
        assertTrue(entregas.get(0).startsWith(hoje));

        String json9001 = mvc.perform(get("/pedidos/entregues").param("inicio", hoje).param("fim", hoje)
                        .param("cpfCliente", "9001"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        List<Number> ids9001 = JsonPath.read(json9001, "$[*].id");
        assertTrue(ids9001.stream().noneMatch(n -> n.longValue() == id));
    }

    @Test
    void ci8_intervaloSemEntregas() throws Exception {
        mvc.perform(get("/pedidos/entregues").param("inicio", "2000-01-01").param("fim", "2000-01-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void ci9_datasInvertidas() throws Exception {
        mvc.perform(get("/pedidos/entregues").param("inicio", "2026-11-30").param("fim", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void ci10_dataInvalida() throws Exception {
        mvc.perform(get("/pedidos/entregues").param("inicio", "30/11/2026").param("fim", "2026-11-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }
}

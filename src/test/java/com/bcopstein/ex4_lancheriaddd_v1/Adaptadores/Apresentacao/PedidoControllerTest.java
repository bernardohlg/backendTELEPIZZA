package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/*
 * Driver de teste de INTEGRACAO do UC6 (sobe o Spring inteiro com o banco H2 do data.sql).
 * Estoque inicial: 30 porcoes de cada ingrediente. Imposto padrao LEI-10001 (10%).
 * Politica de desconto corrente: DESC01 (7% so para quem tem > 3 pedidos em 20 dias).
 *
 * Casos de teste:
 * CI1 - POST /pedidos/submeter com 2 x Pizza calabresa (5500) para o cliente 9001
 *       -> HTTP 200, status APROVADO, valor 11000, desconto 0, impostos 1100, valorCobrado 12100.
 * CI2 - 31 x Pizza margherita (mais que as 30 porcoes em estoque)
 *       -> HTTP 409, aprovado=false, itensIndisponiveis contem o produto 3.
 * CI3 - Cliente inexistente -> HTTP 400 com mensagem de erro.
 *
 * UC7 - Solicitar status de pedido (GET /pedidos/{id}/status):
 * CI4 - Submete um pedido aprovado e consulta o status -> HTTP 200, status APROVADO.
 * CI5 - Pedido inexistente (id 9999) -> HTTP 404.
 *
 * UC8 - Cancelar pedido (PUT /pedidos/{id}/cancelar):
 * CI6 - Cancela um pedido APROVADO -> HTTP 200, status CANCELADO, e o
 *       GET /pedidos/{id}/status passa a devolver CANCELADO.
 * CI7 - Tenta cancelar o mesmo pedido de novo -> HTTP 409 com mensagem de erro.
 * CI8 - Pedido inexistente (id 9999) -> HTTP 404.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class PedidoControllerTest {
    @Autowired
    private MockMvc mvc;

    private String corpo(String cpf, long produto, int qtd) {
        return """
            {"cpfCliente":"%s","enderecoEntrega":"Rua Teste, 1",
             "itens":[{"produtoId":%d,"quantidade":%d}]}
            """.formatted(cpf, produto, qtd);
    }

    @Test
    void ci1_pedidoAprovado() throws Exception {
        mvc.perform(post("/pedidos/submeter").contentType(MediaType.APPLICATION_JSON).content(corpo("9001", 1, 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.valor").value(11000.0))
                .andExpect(jsonPath("$.desconto").value(0.0))
                .andExpect(jsonPath("$.impostos").value(1100.0))
                .andExpect(jsonPath("$.valorCobrado").value(12100.0));
    }

    @Test
    void ci2_pedidoNegadoPorFaltaDeEstoque() throws Exception {
        mvc.perform(post("/pedidos/submeter").contentType(MediaType.APPLICATION_JSON).content(corpo("9001", 3, 31)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.aprovado").value(false))
                .andExpect(jsonPath("$.itensIndisponiveis[0].produtoId").value(3));
    }

    @Test
    void ci3_clienteInexistente() throws Exception {
        mvc.perform(post("/pedidos/submeter").contentType(MediaType.APPLICATION_JSON).content(corpo("0000", 1, 1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro").exists());
    }

    // Submete um pedido aprovado e devolve o numero (id) gerado
    private long submeteAprovado() throws Exception {
        String json = mvc.perform(post("/pedidos/submeter").contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("9002", 2, 1)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    @Test
    void ci4_statusDePedidoAprovado() throws Exception {
        long id = submeteAprovado();
        mvc.perform(get("/pedidos/" + id + "/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("APROVADO"));
    }

    @Test
    void ci5_statusDePedidoInexistente() throws Exception {
        mvc.perform(get("/pedidos/9999/status")).andExpect(status().isNotFound());
    }

    @Test
    void ci6_ci7_cancelaPedidoAprovadoUmaVezSo() throws Exception {
        long id = submeteAprovado();
        mvc.perform(put("/pedidos/" + id + "/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(get("/pedidos/" + id + "/status"))
                .andExpect(jsonPath("$.status").value("CANCELADO"));
        mvc.perform(put("/pedidos/" + id + "/cancelar"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro").exists());
    }

    @Test
    void ci8_cancelaPedidoInexistente() throws Exception {
        mvc.perform(put("/pedidos/9999/cancelar")).andExpect(status().isNotFound());
    }
}

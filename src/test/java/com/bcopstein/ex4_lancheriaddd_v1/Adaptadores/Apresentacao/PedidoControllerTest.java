package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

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
}

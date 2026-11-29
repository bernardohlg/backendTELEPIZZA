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
 * Driver de teste de INTEGRACAO do UC11 (cadastro) e UC12 (login).
 * Sobe o Spring inteiro com o banco H2 em memoria (um banco novo por execucao).
 * Clientes do data.sql (9001 e 9002) nao tem senha cadastrada.
 *
 * Casos de teste:
 * CI1  - POST /usuarios/cadastro com dados validos -> HTTP 201, devolve o cliente sem o campo senha.
 * CI2  - Cadastrar duas vezes o mesmo email/cpf -> HTTP 409.
 * CI3  - Cadastro com senha curta (3 caracteres) -> HTTP 400.
 * CI4  - Cadastro sem nome -> HTTP 400.
 * CI5  - Cadastra e depois POST /usuarios/login com a senha correta -> HTTP 200 com cpf, nome e email.
 * CI6  - Login com senha errada -> HTTP 401.
 * CI7  - Login com email nao cadastrado -> HTTP 401.
 * CI8  - Login com email vazio -> HTTP 400.
 * CI9  - Login de cliente do data.sql (sem senha) -> HTTP 401.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:${random.uuid};DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class UsuarioControllerTest {
    @Autowired
    private MockMvc mvc;

    private String cadastro(String email, String senha, String nome, String cpf) {
        return """
            {"email":"%s","senha":"%s","nome":"%s","cpf":"%s","celular":"51999999999"}
            """.formatted(email, senha, nome, cpf);
    }

    private String login(String email, String senha) {
        return """
            {"email":"%s","senha":"%s"}
            """.formatted(email, senha);
    }

    @Test
    void ci1_cadastroValido() throws Exception {
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("ci1@email.com", "123456", "Cliente Um", "8001")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ci1@email.com"))
                .andExpect(jsonPath("$.cpf").value("8001"))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    void ci2_cadastroDuplicado() throws Exception {
        String corpo = cadastro("ci2@email.com", "123456", "Cliente Dois", "8002");
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated());
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
    }

    @Test
    void ci3_senhaCurta() throws Exception {
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("ci3@email.com", "123", "Cliente Tres", "8003")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ci4_semNome() throws Exception {
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("ci4@email.com", "123456", "", "8004")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ci5_loginCorreto() throws Exception {
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("ci5@email.com", "123456", "Cliente Cinco", "8005")))
                .andExpect(status().isCreated());

        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("ci5@email.com", "123456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cpf").value("8005"))
                .andExpect(jsonPath("$.nome").value("Cliente Cinco"))
                .andExpect(jsonPath("$.email").value("ci5@email.com"));
    }

    @Test
    void ci6_senhaErrada() throws Exception {
        mvc.perform(post("/usuarios/cadastro").contentType(MediaType.APPLICATION_JSON)
                .content(cadastro("ci6@email.com", "123456", "Cliente Seis", "8006")))
                .andExpect(status().isCreated());

        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("ci6@email.com", "errada")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ci7_emailNaoCadastrado() throws Exception {
        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("naoexiste@email.com", "123456")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ci8_emailVazio() throws Exception {
        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("", "123456")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ci9_clienteDoDataSqlSemSenha() throws Exception {
        mvc.perform(post("/usuarios/login").contentType(MediaType.APPLICATION_JSON)
                .content(login("huguinho.pato@email.com", "123456")))
                .andExpect(status().isUnauthorized());
    }
}

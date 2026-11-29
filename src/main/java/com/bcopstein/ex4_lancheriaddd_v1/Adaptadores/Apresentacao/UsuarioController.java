package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.CadastrarClienteUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.ClienteJaCadastradoException;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.CadastrarClienteRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.CadastrarClienteResponse;

@RestController
@RequestMapping("/usuarios")
public class UsuarioController {
    private final CadastrarClienteUC cadastrarClienteUC;

    public UsuarioController(CadastrarClienteUC cadastrarClienteUC) {
        this.cadastrarClienteUC = cadastrarClienteUC;
    }

    // UC11: 201 = cadastrado | 400 = dados invalidos | 409 = cpf ou email ja
    // cadastrado
    @PostMapping("/cadastro")
    @CrossOrigin("*")
    public ResponseEntity<Object> cadastrar(@RequestBody CadastrarClienteRequest request) {
        try {
            CadastrarClienteResponse resp = cadastrarClienteUC.run(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(resp);
        } catch (ClienteJaCadastradoException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("erro", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }
}

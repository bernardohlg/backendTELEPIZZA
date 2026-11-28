package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters.PedidoPresenter;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.SubmeterPedidoUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.SubmeterPedidoRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.SubmeterPedidoResponse;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {
    private final SubmeterPedidoUC submeterPedidoUC;

    public PedidoController(SubmeterPedidoUC submeterPedidoUC) {
        this.submeterPedidoUC = submeterPedidoUC;
    }

    // UC6: 200 = aprovado | 409 = negado por falta de ingredientes | 400 = pedido invalido
    @PostMapping("/submeter")
    @CrossOrigin("*")
    public ResponseEntity<Object> submeterPedido(@RequestBody SubmeterPedidoRequest request) {
        try {
            SubmeterPedidoResponse resp = submeterPedidoUC.run(request);
            PedidoPresenter presenter = PedidoPresenter.de(resp);
            if (!resp.aprovado()) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(presenter);
            }
            return ResponseEntity.ok(presenter);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }
}

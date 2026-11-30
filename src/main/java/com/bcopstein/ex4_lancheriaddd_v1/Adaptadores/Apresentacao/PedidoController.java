package com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters.PagamentoPresenter;
import com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters.PedidoEntreguePresenter;
import com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters.PedidoPresenter;
import com.bcopstein.ex4_lancheriaddd_v1.Adaptadores.Apresentacao.Presenters.StatusPedidoPresenter;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.CancelarPedidoUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.ListarPedidosEntreguesUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.PagarPedidoUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.SolicitarStatusPedidoUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.PagarPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.SubmeterPedidoUC;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.SubmeterPedidoRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.StatusPedidoResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.SubmeterPedidoResponse;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {
    private final SubmeterPedidoUC submeterPedidoUC;
    private final SolicitarStatusPedidoUC solicitarStatusPedidoUC;
    private final CancelarPedidoUC cancelarPedidoUC;
    private final PagarPedidoUC pagarPedidoUC;
    private final ListarPedidosEntreguesUC listarPedidosEntreguesUC;

    public PedidoController(SubmeterPedidoUC submeterPedidoUC, SolicitarStatusPedidoUC solicitarStatusPedidoUC,
            CancelarPedidoUC cancelarPedidoUC, PagarPedidoUC pagarPedidoUC,
            ListarPedidosEntreguesUC listarPedidosEntreguesUC) {
        this.submeterPedidoUC = submeterPedidoUC;
        this.solicitarStatusPedidoUC = solicitarStatusPedidoUC;
        this.cancelarPedidoUC = cancelarPedidoUC;
        this.pagarPedidoUC = pagarPedidoUC;
        this.listarPedidosEntreguesUC = listarPedidosEntreguesUC;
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

    // UC7: 200 = status do pedido | 404 = pedido nao existe
    @GetMapping("/{id}/status")
    @CrossOrigin("*")
    public ResponseEntity<StatusPedidoPresenter> solicitarStatus(@PathVariable(value = "id") long id) {
        StatusPedidoResponse resp = solicitarStatusPedidoUC.run(id);
        if (resp == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(StatusPedidoPresenter.de(resp));
    }

    // UC8: 200 = cancelado | 404 = pedido nao existe | 409 = pedido nao esta APROVADO (ex: ja pago)
    @PutMapping("/{id}/cancelar")
    @CrossOrigin("*")
    public ResponseEntity<Object> cancelarPedido(@PathVariable(value = "id") long id) {
        try {
            StatusPedidoResponse resp = cancelarPedidoUC.run(id);
            if (resp == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(StatusPedidoPresenter.de(resp));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("erro", e.getMessage()));
        }
    }

    // UC9: 200 = pago e encaminhado para a cozinha | 404 = pedido nao existe
    //      409 = pedido nao esta APROVADO (ex: ja pago ou cancelado) ou pagamento recusado
    @PutMapping("/{id}/pagar")
    @CrossOrigin("*")
    public ResponseEntity<Object> pagarPedido(@PathVariable(value = "id") long id) {
        try {
            PagarPedidoResponse resp = pagarPedidoUC.run(id);
            if (resp == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(PagamentoPresenter.de(resp));
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("erro", e.getMessage()));
        }
    }

    // UC10: GET /pedidos/entregues?inicio=AAAA-MM-DD&fim=AAAA-MM-DD[&cpfCliente=...]
    //       200 = lista (pode ser vazia) | 400 = datas invertidas ou invalidas
    @GetMapping("/entregues")
    @CrossOrigin("*")
    public ResponseEntity<Object> listarEntregues(
            @RequestParam(value = "inicio") String inicio,
            @RequestParam(value = "fim") String fim,
            @RequestParam(value = "cpfCliente", required = false) String cpfCliente) {
        try {
            List<PedidoEntreguePresenter> lista = listarPedidosEntreguesUC
                    .run(LocalDate.parse(inicio), LocalDate.parse(fim), cpfCliente).stream()
                    .map(PedidoEntreguePresenter::de)
                    .toList();
            return ResponseEntity.ok(lista);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", "Data invalida (use AAAA-MM-DD): " + e.getParsedString()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }
}

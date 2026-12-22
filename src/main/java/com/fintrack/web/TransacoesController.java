package com.fintrack.web;

import com.fintrack.Transacao;
import java.security.Principal;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/transacoes")
public class TransacoesController {
    private final JdbcTemplate db;

    public TransacoesController(JdbcTemplate db) {
        this.db = db;
    }

    public record Entrada(String descricao, String valor, String tipo, String categoria, LocalDate data) {
        Transacao validar() {
            if (data == null || data.getYear() < 1 || data.getYear() > 9999 ||
                    valor == null || !valor.matches("[0-9]{1,13}([.,][0-9]{1,2})?") ||
                    descricao == null || descricao.length() > 200 ||
                    categoria == null || categoria.length() > 80) {
                throw new IllegalArgumentException();
            }
            return new Transacao(descricao, new BigDecimal(valor.replace(',', '.')), tipo, categoria, data);
        }
    }

    public record Linha(long id, String descricao, String valor, String tipo, String categoria, LocalDate data) {}

    @GetMapping
    public List<Linha> listar(Principal conta, @RequestParam(required = false) String mes,
                              @RequestParam(defaultValue = "") String categoria) {
        String sql = "SELECT * FROM transacoes WHERE usuario=?";
        List<Object> args = new ArrayList<>();
        args.add(conta.getName());
        if (mes != null) {
            var periodo = YearMonth.parse(mes);
            if (periodo.getYear() < 1 || periodo.getYear() > 9999) throw new IllegalArgumentException();
            sql += " AND data BETWEEN ? AND ?";
            args.add(periodo.atDay(1));
            args.add(periodo.atEndOfMonth());
        }
        String busca = categoria.trim().toLowerCase(Locale.ROOT);
        return db.query(sql + " ORDER BY data DESC, id DESC", (rs, i) ->
                new Linha(rs.getLong("id"), rs.getString("descricao"), rs.getBigDecimal("valor").toPlainString(),
                        rs.getString("tipo"), rs.getString("categoria"), rs.getObject("data", LocalDate.class)),
                args.toArray()).stream()
                .filter(t -> t.categoria().toLowerCase(Locale.ROOT).contains(busca)).toList();
    }

    @PostMapping(consumes = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    public void criar(Principal conta, @RequestBody Entrada entrada) {
        var t = entrada.validar();
        db.update("INSERT INTO transacoes (descricao, valor, tipo, categoria, data, usuario) VALUES (?, ?, ?, ?, ?, ?)",
                t.descricao(), t.valor(), t.tipo(), t.categoria(), t.data(), conta.getName());
    }

    @PutMapping(value = "/{id}", consumes = "application/json")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void editar(Principal conta, @PathVariable long id, @RequestBody Entrada entrada) {
        var t = entrada.validar();
        verificar(db.update("UPDATE transacoes SET descricao=?, valor=?, tipo=?, categoria=?, data=? WHERE id=? AND usuario=?",
                t.descricao(), t.valor(), t.tipo(), t.categoria(), t.data(), id, conta.getName()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(Principal conta, @PathVariable long id) {
        verificar(db.update("DELETE FROM transacoes WHERE id=? AND usuario=?", id, conta.getName()));
    }

    private void verificar(int alteradas) {
        if (alteradas == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler({IllegalArgumentException.class, DateTimeException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public void invalido() {}
}

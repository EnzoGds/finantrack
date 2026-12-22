package com.fintrack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

/** An immutable, validated financial transaction. */
public record Transacao(String descricao, BigDecimal valor, String tipo, String categoria, java.time.LocalDate data) {
    public Transacao(String descricao, BigDecimal valor, String tipo, String categoria) {
        this(descricao, valor, tipo, categoria, java.time.LocalDate.now());
    }

    public Transacao {
        descricao = textoObrigatorio(descricao, "Descrição");
        categoria = textoObrigatorio(categoria, "Categoria");
        tipo = textoObrigatorio(tipo, "Tipo").toUpperCase(Locale.ROOT);
        if (!tipo.equals("RECEITA") && !tipo.equals("DESPESA")) {
            throw new IllegalArgumentException("Tipo inválido.");
        }
        valor = Objects.requireNonNull(valor, "Valor");
        try {
            valor = valor.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Use no máximo duas casas decimais.");
        }
        if (valor.signum() <= 0) throw new IllegalArgumentException("Valor deve ser positivo.");
    }

    private static String textoObrigatorio(String texto, String campo) {
        if (texto == null || texto.isBlank()) throw new IllegalArgumentException(campo + " obrigatório.");
        return texto.trim();
    }
}

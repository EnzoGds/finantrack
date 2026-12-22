package com.fintrack;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Stores transactions in a local UTF-8 text file with encoded text fields. */
public final class ArquivoService {
    private final Path arquivo;

    public ArquivoService(Path arquivo) {
        this.arquivo = arquivo.toAbsolutePath();
    }

    public List<Transacao> carregar() throws IOException {
        if (Files.notExists(arquivo)) return new ArrayList<>();
        List<Transacao> transacoes = new ArrayList<>();
        int linha = 0;
        for (String registro : Files.readAllLines(arquivo, StandardCharsets.UTF_8)) {
            linha++;
            if (registro.isBlank()) continue;
            try {
                String[] campos = registro.split("\\|", -1);
                if (campos.length != 4 && campos.length != 5) throw new IllegalArgumentException("Registro inválido.");
                transacoes.add(new Transacao(decodificar(campos[0]), new BigDecimal(campos[1]),
                        campos[2], decodificar(campos[3]),
                        campos.length == 4 ? null : java.time.LocalDate.parse(campos[4])));
            } catch (IllegalArgumentException | java.time.DateTimeException e) {
                throw new IOException("Registro inválido na linha " + linha + ". Arquivo preservado.", e);
            }
        }
        return transacoes;
    }

    public void salvar(List<Transacao> transacoes) throws IOException {
        Files.createDirectories(arquivo.getParent());
        List<String> linhas = transacoes.stream()
                .map(t -> codificar(t.descricao()) + "|" + t.valor().toPlainString() + "|" +
                        t.tipo() + "|" + codificar(t.categoria()) +
                        (t.data() == null ? "" : "|" + t.data()))
                .toList();
        Path temporario = Files.createTempFile(arquivo.getParent(), "transacoes.txt.", ".tmp");
        try {
            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            try {
                Files.move(temporario, arquivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporario);
        }
    }

    private static String codificar(String texto) {
        return Base64.getEncoder().encodeToString(texto.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodificar(String texto) {
        return new String(Base64.getDecoder().decode(texto), StandardCharsets.UTF_8);
    }
}

package com.jackops.rotavital;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Regras de dependência entre contextos e camadas (Parte 2, seção C), conferidas nos
 * imports do código-fonte a cada build. Substitui o ArchUnit citado no plano para não
 * acrescentar dependência ao projeto.
 */
class ArquiteturaTest {

    private static final Path FONTES = Path.of("src", "main", "java", "com", "jackops", "rotavital");
    private static final String BASE = "com.jackops.rotavital.";
    private static final Set<String> CONTEXTOS = Set.of("atendimento", "estoque", "logistica", "cadeiafria",
            "indicadores");
    private static final Pattern PACOTE = Pattern.compile("^package ([\\w.]+);", Pattern.MULTILINE);
    private static final Pattern IMPORT = Pattern.compile("^import ([\\w.]+);", Pattern.MULTILINE);

    private record Dependencia(String arquivo, String pacote, String importado) {
        String contexto() {
            return relativo(pacote).split("\\.")[0];
        }

        String contextoImportado() {
            return relativo(importado).split("\\.")[0];
        }
    }

    @Test
    void dominioNaoDependeDeFrameworkNemDeOutrasCamadas() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Dependencia d : dependencias()) {
            if (!d.pacote().contains(".negocio.dominio")) {
                continue;
            }
            boolean framework = d.importado().startsWith("org.springframework")
                    || d.importado().startsWith("jakarta.");
            boolean outraCamada = d.importado().startsWith(BASE)
                    && !d.importado().startsWith(BASE + "compartilhado.")
                    && !d.importado().startsWith(BASE + d.contexto() + ".negocio.dominio");
            if (framework || outraCamada) {
                violacoes.add(d.arquivo() + " importa " + d.importado());
            }
        }
        assertTrue(violacoes.isEmpty(), () -> "Domínio deve ser Java puro:\n" + String.join("\n", violacoes));
    }

    @Test
    void controllerNaoUsaRepositorio() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Dependencia d : dependencias()) {
            if (d.pacote().endsWith(".apresentacao") && d.importado().contains(".dados.")) {
                violacoes.add(d.arquivo() + " importa " + d.importado());
            }
        }
        assertTrue(violacoes.isEmpty(), () -> "Apresentação só chama a aplicação:\n" + String.join("\n", violacoes));
    }

    @Test
    void aplicacaoNaoDependeDaApresentacao() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Dependencia d : dependencias()) {
            if (d.pacote().contains(".negocio.aplicacao") && d.importado().contains(".apresentacao.")) {
                violacoes.add(d.arquivo() + " importa " + d.importado());
            }
        }
        assertTrue(violacoes.isEmpty(), () -> "Camada de baixo não usa a de cima:\n" + String.join("\n", violacoes));
    }

    @Test
    void contextoSoUsaOutroPelaAplicacaoDele() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Dependencia d : dependencias()) {
            if (!d.importado().startsWith(BASE)) {
                continue;
            }
            String origem = d.contexto();
            String destino = d.contextoImportado();
            if (CONTEXTOS.contains(origem) && CONTEXTOS.contains(destino) && !origem.equals(destino)
                    && !d.importado().startsWith(BASE + destino + ".negocio.aplicacao")) {
                violacoes.add(d.arquivo() + " importa " + d.importado());
            }
        }
        assertTrue(violacoes.isEmpty(),
                () -> "Sem acesso a domínio ou tabela de outro contexto:\n" + String.join("\n", violacoes));
    }

    @Test
    void sharedKernelNaoDependeDosContextos() throws IOException {
        List<String> violacoes = new ArrayList<>();
        for (Dependencia d : dependencias()) {
            if (d.contexto().equals("compartilhado") && d.importado().startsWith(BASE)
                    && !d.contextoImportado().equals("compartilhado")) {
                violacoes.add(d.arquivo() + " importa " + d.importado());
            }
        }
        assertTrue(violacoes.isEmpty(), () -> "Shared kernel fica independente:\n" + String.join("\n", violacoes));
    }

    @Test
    void todoContextoTemAsTresCamadas() {
        for (String contexto : CONTEXTOS) {
            Path raiz = FONTES.resolve(contexto);
            assertTrue(Files.isDirectory(raiz.resolve("apresentacao")), contexto + " sem apresentacao");
            assertTrue(Files.isDirectory(raiz.resolve("negocio").resolve("aplicacao")), contexto + " sem aplicacao");
        }
        for (String contexto : List.of("atendimento", "estoque", "logistica", "cadeiafria")) {
            Path raiz = FONTES.resolve(contexto);
            assertTrue(Files.isDirectory(raiz.resolve("negocio").resolve("dominio")), contexto + " sem dominio");
            assertTrue(Files.isDirectory(raiz.resolve("dados")), contexto + " sem dados");
        }
    }

    private static List<Dependencia> dependencias() throws IOException {
        List<Dependencia> todas = new ArrayList<>();
        try (Stream<Path> arquivos = Files.walk(FONTES)) {
            for (Path arquivo : arquivos.filter(p -> p.toString().endsWith(".java")).toList()) {
                String fonte = Files.readString(arquivo, StandardCharsets.UTF_8);
                Matcher pacote = PACOTE.matcher(fonte);
                if (!pacote.find()) {
                    continue;
                }
                Matcher imports = IMPORT.matcher(fonte);
                while (imports.find()) {
                    todas.add(new Dependencia(FONTES.relativize(arquivo).toString(), pacote.group(1),
                            imports.group(1)));
                }
            }
        }
        return todas;
    }

    private static String relativo(String nome) {
        return nome.startsWith(BASE) ? nome.substring(BASE.length()) : "";
    }
}

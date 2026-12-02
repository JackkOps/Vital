package com.jackops.rotavital.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

import io.cucumber.datatable.DataTable;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Passos do cenário da história âncora (docs/arquitetura/bdd/alocacao-requisicao.feature).
 * Tudo passa pela API REST, como a operadora usaria: cadastro da requisição e das
 * bolsas, alocação e consultas. A limpeza do banco é feita pelo @Before de RotaVitalSteps.
 */
public class AlocacaoRequisicaoSteps {

    @Autowired
    private MockMvc mvc;

    private final ObjectMapper json = new ObjectMapper();

    private Long requisicaoId;
    private final Map<String, Long> idDaBolsa = new HashMap<>();
    private final Map<Long, String> codigoDaBolsa = new HashMap<>();
    private final List<MvcResult> alocacoes = new ArrayList<>();

    @Dado("uma requisição do {string} de {int} bolsas de {string} {string} com urgência {string}")
    public void umaRequisicao(String hospital, int quantidade, String componente, String tipo, String urgencia)
            throws Exception {
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("nomeHospital", hospital);
        corpo.put("tipoSanguineo", TipoSanguineo.deDescricao(tipo).name());
        corpo.put("tipoComponente", componente);
        corpo.put("quantidade", quantidade);
        corpo.put("nivelUrgencia", urgencia);
        requisicaoId = lerJson(enviar("/api/solicitacoes", corpo, 201)).get("id").asLong();
    }

    @Dado("o estoque tem estas bolsas disponíveis de {string}:")
    public void oEstoqueTem(String componente, DataTable tabela) throws Exception {
        LocalDate hoje = LocalDate.now();
        for (Map<String, String> linha : tabela.asMaps()) {
            String codigo = linha.get("identificador");
            Map<String, Object> corpo = new LinkedHashMap<>();
            corpo.put("identificador", codigo);
            corpo.put("tipoSanguineo", TipoSanguineo.deDescricao(linha.get("tipo sanguíneo")).name());
            corpo.put("tipoComponente", componente);
            corpo.put("volume", 300);
            corpo.put("dataColeta", hoje.minusDays(1).toString());
            corpo.put("dataValidade", hoje.plusDays(Long.parseLong(linha.get("dias para vencer"))).toString());
            long id = lerJson(enviar("/api/bolsas", corpo, 201)).get("id").asLong();
            idDaBolsa.put(codigo, id);
            codigoDaBolsa.put(id, codigo);
        }
    }

    @Quando("a operadora aloca bolsas à requisição {int} vezes")
    public void alocaVezes(int vezes) throws Exception {
        for (int i = 0; i < vezes; i++) {
            alocacoes.add(mvc.perform(post("/api/alocacoes/solicitacoes/" + requisicaoId + "/alocar"))
                    .andReturn());
        }
    }

    @Então("as bolsas alocadas são {string} e {string}, nessa ordem")
    public void bolsasAlocadas(String primeira, String segunda) throws Exception {
        assertEquals(List.of(primeira, segunda), List.of(codigoAlocado(0), codigoAlocado(1)));
    }

    @Então("a requisição fica com status {string}")
    public void requisicaoFicaCom(String status) throws Exception {
        MvcResult resultado = mvc.perform(get("/api/solicitacoes/" + requisicaoId)).andReturn();
        assertEquals(status, lerJson(resultado).get("status").asString());
    }

    @Então("a terceira alocação é recusada com a mensagem {string}")
    public void terceiraRecusada(String mensagem) throws Exception {
        MvcResult terceira = alocacoes.get(2);
        assertEquals(409, terceira.getResponse().getStatus());
        assertEquals(mensagem, lerJson(terceira).get("mensagem").asString());
    }

    @Então("as bolsas {string} e {string} continuam com status {string}")
    public void continuamCom(String primeira, String segunda, String status) throws Exception {
        for (String codigo : List.of(primeira, segunda)) {
            MvcResult resultado = mvc.perform(get("/api/bolsas/" + idDaBolsa.get(codigo))).andReturn();
            assertEquals(status, lerJson(resultado).get("status").asString(), codigo);
        }
    }

    private String codigoAlocado(int indice) throws Exception {
        MvcResult resultado = alocacoes.get(indice);
        assertEquals(200, resultado.getResponse().getStatus(), "alocação " + (indice + 1));
        return codigoDaBolsa.get(lerJson(resultado).get("bolsaId").asLong());
    }

    private MvcResult enviar(String url, Map<String, Object> corpo, int statusEsperado) throws Exception {
        MvcResult resultado = mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(corpo))).andReturn();
        assertEquals(statusEsperado, resultado.getResponse().getStatus(), resultado.getResponse().getContentAsString());
        return resultado;
    }

    private JsonNode lerJson(MvcResult resultado) throws Exception {
        return json.readTree(resultado.getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }
}

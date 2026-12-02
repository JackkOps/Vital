package com.jackops.rotavital.infraestrutura.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "RENDER_GIT_COMMIT=abc123")
@AutoConfigureMockMvc
class VersaoControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void informaOCommitNoAr() throws Exception {
        mvc.perform(get("/api/versao"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commit").value("abc123"));
    }
}

package com.fintrack.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:teste;MODE=PostgreSQL",
    "spring.datasource.username=sa", "spring.datasource.password="
})
@AutoConfigureMockMvc
class ApiTest {
    @Autowired MockMvc mvc;

    @Test
    void cicloCompleto() throws Exception {
        String api = "/api/transacoes";
        String item = """
                {"descricao":"Livro","valor":"23,50","tipo":"DESPESA","categoria":"Estudos","data":"2024-02-29"}
                """;
        mvc.perform(post(api).contentType("application/json").content(item.replace("23,50", "0")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(api).contentType("application/json").content(item)).andExpect(status().isCreated());
        mvc.perform(get(api + "?mes=2024-02&categoria=EST"))
                .andExpect(jsonPath("$[0].valor").value("23.50"));
        mvc.perform(get(api + "?mes=2024-03")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get(api + "?mes=2024-13")).andExpect(status().isBadRequest());
        mvc.perform(put(api + "/1").contentType("application/json").content(item.replace("Livro", "Curso")))
                .andExpect(status().isNoContent());
        mvc.perform(get(api)).andExpect(jsonPath("$[0].descricao").value("Curso"));
        mvc.perform(delete(api + "/1")).andExpect(status().isNoContent());
        mvc.perform(delete(api + "/1")).andExpect(status().isNotFound());
    }
}

package tn.esprit.medicare.certificate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:crud;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.jpa.hibernate.ddl-auto=create-drop", "eureka.client.enabled=false",
    "medicare.messaging.enabled=false", "spring.cloud.config.enabled=false"
})
@AutoConfigureMockMvc
@Transactional
class SwaggerCrudTest {
    @Autowired MockMvc mvc;
    @Autowired com.fasterxml.jackson.databind.ObjectMapper json;
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager em;


    @Test
    void exerciseCrud() throws Exception {
        String url = "/api/certificates/templates";
        String body = "{\"label\":\"Demo\",\"content\":\"Fictif\"}";
        mvc.perform(post(url).contentType(APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        var result = mvc.perform(post(url).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        String target = url + "/" + json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get(url)).andExpect(status().isOk());
        mvc.perform(get(target)).andExpect(status().isOk());
        mvc.perform(put(target).contentType(APPLICATION_JSON).content(body.replace("Demo","Updated")))
                .andExpect(status().isOk());
        em.flush();
        mvc.perform(get(target)).andExpect(content().string(org.hamcrest.Matchers.containsString("Updated")));
        mvc.perform(delete(target)).andExpect(status().isNoContent());
        em.flush();
        mvc.perform(get(target)).andExpect(status().isNotFound());
    }

    @Test
    void publishedInOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("/api/certificates/templates")));
    }
}

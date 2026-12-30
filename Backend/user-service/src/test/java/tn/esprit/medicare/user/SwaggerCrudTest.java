package tn.esprit.medicare.user;

import tn.esprit.medicare.user.entity.User;
import tn.esprit.medicare.user.enums.Role;
import tn.esprit.medicare.user.service.AuthService;
import tn.esprit.medicare.user.dto.UserResponse;
import static org.mockito.Mockito.*;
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
    @org.springframework.boot.test.mock.mockito.MockBean AuthService auth;

    @Test
    void exerciseCrud() throws Exception {
        var doctor = new User();
        doctor.setRole(Role.DOCTOR);
        doctor.setFirstName("Demo");
        doctor.setLastName("Test");
        doctor.setEmail("doctor@example.test");
        em.persist(doctor);
        em.flush();
        var profile = mock(UserResponse.class);
        when(auth.me("Bearer demo")).thenReturn(profile);
        when(profile.id()).thenReturn(doctor.getId());
        String body = "{\"date\":\"" + java.time.LocalDate.now().plusDays(2)
                + "\",\"startTime\":\"09:00\",\"endTime\":\"09:30\"}";
        String create = "/api/users/" + doctor.getId() + "/availabilities";
        var result = mvc.perform(post(create).contentType(APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn();
        String url = "/api/availabilities/" + json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(get(url)).andExpect(status().isOk());
        mvc.perform(put(url).header("Authorization","Bearer demo").contentType(APPLICATION_JSON)
                .content(body.replace("09:30","09:45"))).andExpect(status().isOk());
        mvc.perform(post(create).contentType(APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        mvc.perform(post(create).contentType(APPLICATION_JSON).content(body.replace("09:", "10:")))
                .andExpect(status().isCreated());
        mvc.perform(put(url).header("Authorization","Bearer demo").contentType(APPLICATION_JSON)
                .content(body.replace("09:30","10:15"))).andExpect(status().isConflict());
        mvc.perform(patch(url + "/book")).andExpect(status().isOk());
        mvc.perform(put(url).header("Authorization","Bearer demo").contentType(APPLICATION_JSON)
                .content(body)).andExpect(status().isConflict());
        mvc.perform(patch(url + "/release")).andExpect(status().isOk());
        when(profile.id()).thenReturn(-1L);
        mvc.perform(put(url).header("Authorization","Bearer demo").contentType(APPLICATION_JSON)
                .content(body)).andExpect(status().isForbidden());
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        em.flush();
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void publishedInOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/availabilities/{slotId}'].put").exists());
    }
}

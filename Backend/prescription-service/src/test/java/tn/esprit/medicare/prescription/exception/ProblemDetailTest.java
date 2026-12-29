package tn.esprit.medicare.prescription.exception;

import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProblemDetailTest {
    @RestController
    static class Sample {
        @GetMapping("/sample")
        public String missing() { throw new ResourceNotFoundException("Introuvable"); }
    }

    @Test void exposesProblemJsonWithLegacyMessage() throws Exception {
        MockMvcBuilders.standaloneSetup(new Sample())
            .setControllerAdvice(new GlobalExceptionHandler()).build()
            .perform(get("/sample"))
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.detail").value("Introuvable"))
            .andExpect(jsonPath("$.message").value("Introuvable"))
            .andExpect(jsonPath("$.path").value("/sample"));
    }
}

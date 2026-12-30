package edu.sst.filmfestivalsubmissionportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.transaction.Transactional;

@SpringBootTest(classes = {
        FilmFestivalSubmissionPortalApplication.class,
        FilmmakerProfileApiIntegrationTests.CatchAllTestConfig.class
})
@AutoConfigureMockMvc
@Transactional
@Import(FilmmakerProfileApiIntegrationTests.CatchAllTestConfig.class)
class FilmmakerProfileApiIntegrationTests {

    @Configuration(proxyBeanMethods = false)
    static class CatchAllTestConfig {
        @Bean
        SimulatedCatchAllController simulatedCatchAllController() {
            return new SimulatedCatchAllController();
        }
    }

    @RestController
    static class SimulatedCatchAllController {
        @GetMapping("/test/simulated-exception")
        public void failUnexpectedly() {
            throw new IllegalStateException("Simulated unexpected exception");
        }
    }

    @Autowired MockMvc mockMvc;

    @Test
    void createReadPatchAndDuplicateEmailFlow() throws Exception {
        String email = "profile-" + UUID.randomUUID() + "@example.test";
        String create = """
                {"name":"Mira Sen","email":"%s","bio":"Independent documentary filmmaker","tags":["documentary"]}
                """.formatted(email);

        MvcResult created = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(create))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Mira Sen"))
                .andReturn();

        long id = new tools.jackson.databind.ObjectMapper()
                .readTree(created.getResponse().getContentAsString()).get("id").longValue();

        mockMvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Award-winning documentary filmmaker\",\"tags\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Award-winning documentary filmmaker"))
                .andExpect(jsonPath("$.tags").isEmpty());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(create))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errors").isMap());
    }

    @Test
    void invalidCreatePatchAndMissingResourceReturnJsonErrors() throws Exception {
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"bad\",\"bio\":\"x\",\"tags\":[\"\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors.name").exists());

        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(patch("/api/profiles/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/{id}", 9223372036854775807L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        mockMvc.perform(get("/api/profiles/{id}", 0))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/profiles/search?page=0&size=10"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/profiles?size=abc"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/profiles/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed());
        mockMvc.perform(post("/api/profiles")
                        .content("{\"name\":\"Mira Sen\"}"))
                .andExpect(status().isUnsupportedMediaType());

        mockMvc.perform(get("/test/simulated-exception"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Internal server error"))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}

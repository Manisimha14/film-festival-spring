package edu.sst.filmfestivalsubmissionportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import jakarta.transaction.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaginationSearchApiIntegrationTests {

    @Autowired MockMvc mockMvc;
    @Autowired FilmEntryRepository entries;
    @Autowired FilmmakerProfileRepository profiles;

    @BeforeEach
    void clean() {
        entries.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void paginationSearchAndOutOfRangePages() throws Exception {
        long ownerId = 0;
        for (int i = 0; i < 12; i++) {
            String email = "page-" + i + "-" + UUID.randomUUID() + "@example.test";
            var result = mockMvc.perform(post("/api/profiles")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Filmmaker %d","email":"%s","bio":"Independent documentary filmmaker","tags":["documentary","tag-%d"]}
                                    """.formatted(i, email, i)))
                    .andExpect(status().isCreated())
                    .andReturn();
            if (i == 0) {
                ownerId = new tools.jackson.databind.ObjectMapper()
                        .readTree(result.getResponse().getContentAsString()).get("id").longValue();
            }
        }

        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Night Market","synopsis":"Short documentary about an evening market","tags":["documentary"],"ownerId":%d}
                                """.formatted(ownerId)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/profiles?page=0&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(5))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true));

        mockMvc.perform(get("/api/profiles?page=99&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(12))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles/search?tag=DOCUMENTARY&page=0&size=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(12));

        mockMvc.perform(get("/api/listings/search?tag=DOCUMENTARY&page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/listings/search?tag=missing&page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/api/profiles?page=-1"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings?size=101"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/listings/search?tag=&page=0&size=10"))
                .andExpect(status().isBadRequest());
    }
}

package edu.sst.filmfestivalsubmissionportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import jakarta.transaction.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FilmEntryApiIntegrationTests {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired FilmEntryRepository entries;
    @Autowired FilmmakerProfileRepository profiles;

    @BeforeEach
    void clean() {
        entries.deleteAll();
        profiles.deleteAll();
    }

    @Test
    void createReadReplacePatchAndOwnerFlow() throws Exception {
        String email = "owner-" + UUID.randomUUID() + "@example.test";
        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Mira Sen","email":"%s","bio":"Independent documentary filmmaker","tags":["documentary"]}
                                """.formatted(email)))
                .andExpect(status().isCreated())
                .andReturn();
        long ownerId = objectMapper.readTree(profileResult.getResponse().getContentAsString()).get("id").longValue();

        MvcResult listingResult = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Night Market","synopsis":"Short documentary about an evening market","tags":["documentary"],"ownerId":%d}
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andReturn();
        JsonNode listing = objectMapper.readTree(listingResult.getResponse().getContentAsString());
        long listingId = listing.get("id").longValue();

        mockMvc.perform(get("/api/listings/{id}", listingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Night Market"));

        mockMvc.perform(patch("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tags\":[],\"synopsis\":\"Updated documentary synopsis\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags").isEmpty())
                .andExpect(jsonPath("$.title").value("Night Market"));

        mockMvc.perform(put("/api/listings/{id}", listingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Night Market","synopsis":"Final replacement synopsis","tags":["short-film"],"ownerId":%d}
                                """.formatted(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.synopsis").value("Final replacement synopsis"));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}?page=0&size=10", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void invalidListingAndOwnerCasesReturnErrors() throws Exception {
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"synopsis\":\"x\",\"tags\":null,\"ownerId\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(patch("/api/listings/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerId\":null}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 9223372036854775807L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors").isEmpty());

        mockMvc.perform(get("/api/listings/{id}", 0))
                .andExpect(status().isBadRequest());
    }
}

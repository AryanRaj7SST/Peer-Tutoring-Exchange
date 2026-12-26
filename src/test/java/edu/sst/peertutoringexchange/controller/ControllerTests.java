package edu.sst.peertutoringexchange.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void profileEndpointsReturnExpectedStatusCodes() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha@example.test",
                                  "bio": "Teaches Java to beginners",
                                  "subjectTags": ["Java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.subjectTags[0]").value("java"))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate email -> 409
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Other Tutor",
                                  "email": "ASHA@example.test",
                                  "bio": "Teaches SQL",
                                  "subjectTags": ["sql"]
                                }
                                """))
                .andExpect(status().isConflict());

        // Invalid input -> 400
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "   ",
                                  "email": "not-an-email",
                                  "bio": "Bio",
                                  "subjectTags": ["java"]
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Blank PATCH field -> 400
        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "bio": "   " }
                                """))
                .andExpect(status().isBadRequest());

        // Read, replace, patch, search -> 200
        mockMvc.perform(get("/api/profiles")).andExpect(status().isOk());
        mockMvc.perform(get("/api/profiles/{id}", id)).andExpect(status().isOk());

        mockMvc.perform(put("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha@example.test",
                                  "bio": "Teaches Java and OOP",
                                  "subjectTags": ["java", "oop"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Teaches Java and OOP"));

        mockMvc.perform(patch("/api/profiles/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "bio": "Updated bio", "name": null }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.bio").value("Updated bio"));

        mockMvc.perform(get("/api/profiles/search").param("tag", "JAVA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        // Missing record -> 404
        mockMvc.perform(get("/api/profiles/9999")).andExpect(status().isNotFound());
    }

    @Test
    void listingEndpointsReturnExpectedStatusCodes() throws Exception {
        MvcResult profileResult = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha Rao",
                                  "email": "asha@example.test",
                                  "bio": "Teaches Java to beginners",
                                  "subjectTags": ["java"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        long ownerId = objectMapper.readTree(profileResult.getResponse().getContentAsString()).get("id").asLong();

        // Unknown owner on create -> 404
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java collections practice",
                                  "description": "Beginner exercises on lists and maps",
                                  "topicTags": ["collections"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        // Invalid input -> 400
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "description": "Desc",
                                  "topicTags": ["collections"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isBadRequest());

        // Create -> 201
        MvcResult created = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java collections practice",
                                  "description": "Beginner exercises on lists and maps",
                                  "topicTags": ["Collections"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topicTags[0]").value("collections"))
                .andExpect(jsonPath("$.ownerId").value(ownerId))
                .andReturn();

        long id = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/listings")).andExpect(status().isOk());
        mockMvc.perform(get("/api/listings/{id}", id)).andExpect(status().isOk());
        mockMvc.perform(get("/api/listings/search").param("tag", "COLLECTIONS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id));

        mockMvc.perform(put("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java maps practice",
                                  "description": "Updated exercises",
                                  "topicTags": ["maps"],
                                  "ownerId": %d
                                }
                                """.formatted(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java maps practice"));

        mockMvc.perform(patch("/api/listings/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "Patched title", "description": null }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Patched title"))
                .andExpect(jsonPath("$.description").value("Updated exercises"));

        // Missing record and unknown owner -> 404
        mockMvc.perform(get("/api/listings/9999")).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/listings/by-owner/9999")).andExpect(status().isNotFound());
    }
}

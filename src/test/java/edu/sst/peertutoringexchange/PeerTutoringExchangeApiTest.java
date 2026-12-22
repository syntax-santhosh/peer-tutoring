package edu.sst.peertutoringexchange;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.sst.peertutoringexchange.repository.TutorProfileRepository;
import edu.sst.peertutoringexchange.repository.TutoringOfferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PeerTutoringExchangeApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TutoringOfferRepository tutoringOfferRepository;

    @Autowired
    private TutorProfileRepository tutorProfileRepository;

    @BeforeEach
    void setUp() {
        tutoringOfferRepository.deleteAll();
        tutorProfileRepository.deleteAll();
    }

    @Test
    void fullSampleWalkthroughAndTagSearch() throws Exception {
        Long ashaId = createProfile(
                "Asha Rao",
                "asha@example.test",
                "Teaches Java to beginners",
                "[\"java\"]"
        );

        Long offerId = createOffer(
                "Java collections practice",
                "Beginner exercises on lists and maps",
                "[\"collections\"]",
                ashaId
        );

        mockMvc.perform(get("/api/profiles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ashaId))
                .andExpect(jsonPath("$[0].name").value("Asha Rao"));

        mockMvc.perform(get("/api/profiles/{id}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.test"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java")));

        mockMvc.perform(get("/api/profiles/search").param("tag", "JaVa"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ashaId));

        mockMvc.perform(get("/api/listings/search").param("tag", "COLLECTIONS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(offerId))
                .andExpect(jsonPath("$[0].ownerId").value(ashaId));

        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Java collections practice"));

        // No matches return empty array
        mockMvc.perform(get("/api/profiles/search").param("tag", "rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/listings/search").param("tag", "rust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void replaceAndPatchBehaviorIncludingExplicitNull() throws Exception {
        Long profileId = createProfile(
                "Asha Rao",
                "asha@example.test",
                "Teaches Java to beginners",
                "[\"java\"]"
        );

        // PUT replaces full editable state
        mockMvc.perform(put("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Asha K. Rao",
                                  "email": "asha.k@example.test",
                                  "bio": "Teaches core Java and Spring Boot",
                                  "tags": ["java", "spring"]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Asha K. Rao"))
                .andExpect(jsonPath("$.email").value("asha.k@example.test"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring")));

        // PATCH updates bio only; explicit null name preserves existing name
        mockMvc.perform(patch("/api/profiles/{id}", profileId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": null,
                                  "bio": "Updated bio only"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.name").value("Asha K. Rao"))
                .andExpect(jsonPath("$.email").value("asha.k@example.test"))
                .andExpect(jsonPath("$.bio").value("Updated bio only"))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("java", "spring")));

        Long offerId = createOffer(
                "Java collections practice",
                "Beginner exercises on lists and maps",
                "[\"collections\"]",
                profileId
        );

        // PATCH listing title only; explicit null description preserves existing description
        mockMvc.perform(patch("/api/listings/{id}", offerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Java collections lab",
                                  "description": null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(offerId))
                .andExpect(jsonPath("$.title").value("Java collections lab"))
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"))
                .andExpect(jsonPath("$.ownerId").value(profileId));
    }

    @Test
    void errorStatusesForInvalidInputMissingRecordsAndDuplicateEmail() throws Exception {
        Long ashaId = createProfile(
                "Asha Rao",
                "asha@example.test",
                "Teaches Java to beginners",
                "[\"java\"]"
        );

        // 409 Conflict for duplicate email (case-insensitive)
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Duplicate Tutor",
                                  "email": "ASHA@EXAMPLE.TEST",
                                  "bio": "Another tutor",
                                  "tags": ["java"]
                                }
                                """))
                .andExpect(status().isConflict());

        // 400 Bad Request for invalid profile input
        mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "",
                                  "email": "not-an-email",
                                  "bio": "",
                                  "tags": []
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 400 Bad Request for blank tag search
        mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
                .andExpect(status().isBadRequest());

        // 404 Not Found for missing profile and missing listing
        mockMvc.perform(get("/api/profiles/9999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/9999"))
                .andExpect(status().isNotFound());

        // 404 Not Found for unknown owner on create and by-owner lookup
        mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Orphan listing",
                                  "description": "Should fail",
                                  "tags": ["java"],
                                  "ownerId": 9999
                                }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/listings/by-owner/9999"))
                .andExpect(status().isNotFound());

        // Valid owner with no listings returns 200 and []
        mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ashaId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private Long createProfile(String name, String email, String bio, String tagsJson) throws Exception {
        String body = """
                {
                  "name": "%s",
                  "email": "%s",
                  "bio": "%s",
                  "tags": %s
                }
                """.formatted(name, email, bio, tagsJson);

        MvcResult result = mockMvc.perform(post("/api/profiles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    private Long createOffer(String title, String description, String tagsJson, Long ownerId) throws Exception {
        String body = """
                {
                  "title": "%s",
                  "description": "%s",
                  "tags": %s,
                  "ownerId": %d
                }
                """.formatted(title, description, tagsJson, ownerId);

        MvcResult result = mockMvc.perform(post("/api/listings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asLong();
    }
}

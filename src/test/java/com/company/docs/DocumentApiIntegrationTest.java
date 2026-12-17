package com.company.docs;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.docs.dto.CreateDocumentRequest;
import com.company.docs.entity.DocumentStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class DocumentApiIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("pgvector/pgvector:pg16")
            .withDatabaseName("documentation_platform")
            .withUsername("docs")
            .withPassword("docs");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createsRetrievesAndSearchesDocument() throws Exception {
        String spaceName = "Work " + UUID.randomUUID();
        UUID categoryId = createCategory(spaceName, "Deployment");
        String id = createDocument("Payment Service Deployment", categoryId, DocumentStatus.DRAFT, "Michael");

        mockMvc.perform(get("/api/documents/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)))
                .andExpect(jsonPath("$.spaceName", is(spaceName)))
                .andExpect(jsonPath("$.categoryName", is("Deployment")))
                .andExpect(jsonPath("$.author", is("Michael")));

        mockMvc.perform(get("/api/documents/search")
                        .param("keyword", "payment")
                        .param("categoryId", categoryId.toString())
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id", is(id)));
    }

    @Test
    void rejectsInvalidCreateRequest() throws Exception {
        UUID categoryId = UUID.randomUUID();
        CreateDocumentRequest request = new CreateDocumentRequest(
                "",
                categoryId,
                "Content",
                DocumentStatus.DRAFT,
                "Michael"
        );

        mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", is("Request validation failed")));
    }

    @Test
    void supportsGraphqlDocumentQuery() throws Exception {
        String spaceName = "Work " + UUID.randomUUID();
        UUID categoryId = createCategory(spaceName, "Development");
        String id = createDocument("Redis Development Notes", categoryId, DocumentStatus.PUBLISHED, "Avery");
        String query = """
                query($id: ID!) {
                  document(id: $id) {
                    id
                    title
                    spaceName
                    categoryName
                    status
                    author
                  }
                }
                """;

        mockMvc.perform(post("/api/graphql")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "query", query,
                                "variables", Map.of("id", id)
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.document.id", is(id)))
                .andExpect(jsonPath("$.data.document.spaceName", is(spaceName)))
                .andExpect(jsonPath("$.data.document.categoryName", is("Development")))
                .andExpect(jsonPath("$.data.document.status", is("PUBLISHED")));
    }

    @Test
    void exposesHealthEndpoint() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("UP")));
    }

    private UUID createCategory(String spaceName, String categoryName) throws Exception {
        UUID spaceId = createResource("/api/spaces", Map.of(
                "name", spaceName,
                "description", spaceName + " documentation"
        ));
        return createResource("/api/categories", Map.of(
                "spaceId", spaceId,
                "name", categoryName,
                "description", categoryName + " notes"
        ));
    }

    private UUID createResource(String path, Map<String, Object> request) throws Exception {
        MvcResult result = mockMvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return UUID.fromString(body.get("id").asText());
    }

    private String createDocument(String title, UUID categoryId, DocumentStatus status, String author) throws Exception {
        CreateDocumentRequest request = new CreateDocumentRequest(
                title,
                categoryId,
                "Deployment instructions include PostgreSQL migrations.",
                status,
                author
        );

        MvcResult result = mockMvc.perform(post("/api/documents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("id").asText();
    }
}

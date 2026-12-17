package com.company.docs.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.docs.dto.CreateDocumentRequest;
import com.company.docs.dto.UpdateDocumentRequest;
import com.company.docs.entity.Category;
import com.company.docs.entity.Document;
import com.company.docs.entity.DocumentStatus;
import com.company.docs.entity.Space;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DocumentMapperTest {

    private final DocumentMapper mapper = new DocumentMapper();

    @Test
    void mapsCreateRequestToEntity() {
        Category category = category("Work", "Deployment");
        CreateDocumentRequest request = new CreateDocumentRequest(
                "Payment Service Deployment",
                category.getId(),
                "Deployment instructions",
                DocumentStatus.DRAFT,
                "Michael"
        );

        Document document = mapper.toEntity(request, category);

        assertThat(document.getTitle()).isEqualTo("Payment Service Deployment");
        assertThat(document.getCategory()).isEqualTo(category);
        assertThat(document.getContent()).isEqualTo("Deployment instructions");
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.DRAFT);
        assertThat(document.getAuthor()).isEqualTo("Michael");
    }

    @Test
    void updatesEntityFromRequest() {
        Document document = new Document();
        Category category = category("Work", "Test");
        UpdateDocumentRequest request = new UpdateDocumentRequest(
                "Updated",
                category.getId(),
                "Updated content",
                DocumentStatus.REVIEW,
                "Dana"
        );

        mapper.updateEntity(document, request, category);

        assertThat(document.getTitle()).isEqualTo("Updated");
        assertThat(document.getCategory()).isEqualTo(category);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.REVIEW);
        assertThat(document.getAuthor()).isEqualTo("Dana");
    }

    private Category category(String spaceName, String categoryName) {
        Space space = new Space();
        space.setId(UUID.randomUUID());
        space.setName(spaceName);
        Category category = new Category();
        category.setId(UUID.randomUUID());
        category.setSpace(space);
        category.setName(categoryName);
        return category;
    }
}

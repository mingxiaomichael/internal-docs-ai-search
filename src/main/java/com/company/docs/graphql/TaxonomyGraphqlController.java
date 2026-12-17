package com.company.docs.graphql;

import com.company.docs.dto.CategoryResponse;
import com.company.docs.dto.CreateCategoryRequest;
import com.company.docs.dto.CreateSpaceRequest;
import com.company.docs.dto.SpaceResponse;
import com.company.docs.dto.UpdateCategoryRequest;
import com.company.docs.dto.UpdateSpaceRequest;
import com.company.docs.service.CategoryService;
import com.company.docs.service.SpaceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.validation.annotation.Validated;

@Controller
@Validated
public class TaxonomyGraphqlController {

    private final SpaceService spaceService;
    private final CategoryService categoryService;

    public TaxonomyGraphqlController(SpaceService spaceService, CategoryService categoryService) {
        this.spaceService = spaceService;
        this.categoryService = categoryService;
    }

    @QueryMapping
    public SpaceResponse space(@Argument UUID id) {
        return spaceService.getSpace(id);
    }

    @QueryMapping
    public List<SpaceResponse> spaces() {
        return spaceService.listSpaces();
    }

    @QueryMapping
    public CategoryResponse category(@Argument UUID id) {
        return categoryService.getCategory(id);
    }

    @QueryMapping
    public List<CategoryResponse> categories(@Argument UUID spaceId) {
        return categoryService.listCategories(spaceId);
    }

    @MutationMapping
    public UUID createSpace(@Valid @Argument("input") CreateSpaceRequest request) {
        return spaceService.createSpace(request);
    }

    @MutationMapping
    public SpaceResponse updateSpace(@Argument UUID id, @Valid @Argument("input") UpdateSpaceRequest request) {
        return spaceService.updateSpace(id, request);
    }

    @MutationMapping
    public Boolean deleteSpace(@Argument UUID id) {
        spaceService.deleteSpace(id);
        return true;
    }

    @MutationMapping
    public UUID createCategory(@Valid @Argument("input") CreateCategoryRequest request) {
        return categoryService.createCategory(request);
    }

    @MutationMapping
    public CategoryResponse updateCategory(@Argument UUID id, @Valid @Argument("input") UpdateCategoryRequest request) {
        return categoryService.updateCategory(id, request);
    }

    @MutationMapping
    public Boolean deleteCategory(@Argument UUID id) {
        categoryService.deleteCategory(id);
        return true;
    }
}

package com.company.docs.exception;

import java.util.UUID;
import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends ApiException {

    public ResourceNotFoundException(String resourceName, UUID id) {
        super(HttpStatus.NOT_FOUND, resourceName.toUpperCase() + "_NOT_FOUND", resourceName + " not found: " + id);
    }
}

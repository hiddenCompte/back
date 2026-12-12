package com.example.shop.common;

/** À transformer en HTTP 404 dans le gestionnaire d'erreurs global. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}

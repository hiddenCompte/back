package com.example.shop.common;

/** À transformer en HTTP 409 dans le gestionnaire d'erreurs global. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}

package com.example.shop.common;

/**
 * Erreur de validation métier liée à un champ précis (règle impossible à exprimer
 * avec une annotation). À transformer en HTTP 400 avec {"errors": {champ: message}}
 * dans le gestionnaire d'erreurs global.
 */
public class FieldValidationException extends RuntimeException {

    private final String field;

    public FieldValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}

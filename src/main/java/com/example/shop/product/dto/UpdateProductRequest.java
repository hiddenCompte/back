
package com.example.shop.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Modification d'un produit : le formulaire envoie tous les champs (remplacement complet).
 * Le stock n'y figure pas : il ne change que par des mouvements de stock.
 */
public record UpdateProductRequest(
        @NotBlank(message = "Le nom du produit est obligatoire.")
        @Size(max = 200, message = "200 caractères maximum.")
        String name,

        @Size(max = 5000, message = "5000 caractères maximum.")
        String description,

        // null = produit sans catégorie
        UUID categoryId,

        @NotNull(message = "Le prix de vente est obligatoire.")
        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal price,

        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal priceBeforeDiscount,

        @NotNull(message = "Le coût est obligatoire.")
        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal cost,

        @NotNull(message = "Les frais de livraison sont obligatoires.")
        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal deliveryFee,

        @NotNull(message = "Le coût de livraison est obligatoire.")
        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal deliveryCost,

        @NotNull Boolean trackStock,

        @NotNull(message = "Le seuil d'alerte est obligatoire.")
        @Min(value = 0, message = "Doit être supérieur ou égal à 0.")
        Integer lowStockThreshold,

        @NotNull Boolean allowOpenBeforePayment,
        @NotNull Boolean fragile,

        @Size(max = 500, message = "500 caractères maximum.")
        String packagingNote,

        @NotNull Boolean active
) {}

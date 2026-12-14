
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
 * Création d'un produit. Seuls le nom et le prix de vente sont obligatoires :
 * les champs absents prennent la valeur par défaut de la base.
 * Aucun companyId ici : la boutique est celle de l'utilisateur, déterminée par le serveur.
 */
public record CreateProductRequest(
        @NotBlank(message = "Le nom du produit est obligatoire.")
        @Size(max = 200, message = "200 caractères maximum.")
        String name,

        @Size(max = 5000, message = "5000 caractères maximum.")
        String description,

        UUID categoryId,

        @NotNull(message = "Le prix de vente est obligatoire.")
        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal price,

        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal priceBeforeDiscount,

        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal cost,

        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal deliveryFee,

        @DecimalMin(value = "0", message = "Doit être supérieur ou égal à 0.")
        @Digits(integer = 11, fraction = 3, message = "3 décimales maximum.")
        BigDecimal deliveryCost,

        Boolean trackStock,

        // Stock de départ (ignoré si trackStock vaut false)
        @Min(value = 0, message = "Doit être supérieur ou égal à 0.")
        Integer stockQuantity,

        @Min(value = 0, message = "Doit être supérieur ou égal à 0.")
        Integer lowStockThreshold,

        Boolean allowOpenBeforePayment,
        Boolean fragile,

        @Size(max = 500, message = "500 caractères maximum.")
        String packagingNote,

        Boolean active
) {}

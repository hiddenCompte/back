package com.example.shop.stock;

import com.example.shop.company.ActiveCompanyProvider;
import com.example.shop.product.dto.ProductResponse;
import com.example.shop.stock.dto.RestockRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/products/{productId}/stock")
public class StockController {

    private final StockService stockService;
    private final ActiveCompanyProvider activeCompany;

    public StockController(StockService stockService, ActiveCompanyProvider activeCompany) {
        this.stockService = stockService;
        this.activeCompany = activeCompany;
    }

    @PostMapping("/restock")
    public ProductResponse restock(@PathVariable UUID productId,
                                   @Valid @RequestBody RestockRequest request) {
        return stockService.restock(activeCompany.requireActive().getId(), productId, request);
    }
}
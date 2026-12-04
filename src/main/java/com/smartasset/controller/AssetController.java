package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.model.Asset;
import com.smartasset.service.AssetService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public List<Asset> listAssets(
            HttpServletRequest request,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String warrantyStatus) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return assetService.listAssets(userId, search, category, warrantyStatus);
    }

    @GetMapping("/{id}")
    public Asset getAsset(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return assetService.getAsset(userId, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Asset createAsset(HttpServletRequest request, @RequestBody Asset payload) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return assetService.createAsset(userId, payload);
    }

    @PutMapping("/{id}")
    public Asset updateAsset(HttpServletRequest request, @PathVariable Long id, @RequestBody Asset payload) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return assetService.updateAsset(userId, id, payload);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteAsset(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        assetService.deleteAsset(userId, id);
        return Map.of("message", "Product/asset deleted successfully", "id", id);
    }
}


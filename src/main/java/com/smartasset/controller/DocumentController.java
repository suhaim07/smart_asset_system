package com.smartasset.controller;

import com.smartasset.config.AuthInterceptor;
import com.smartasset.model.DocumentFile;
import com.smartasset.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final FileStorageService storageService;

    public DocumentController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    @GetMapping
    public List<DocumentFile> listDocuments(
            HttpServletRequest request,
            @RequestParam(required = false) Long assetId) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        if (assetId != null) {
            return storageService.listAssetDocuments(userId, assetId);
        }
        return storageService.listUserDocuments(userId);
    }

    @PostMapping("/upload")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentFile uploadDocument(
            HttpServletRequest request,
            @RequestParam Long assetId,
            @RequestParam(defaultValue = "PURCHASE_BILL") String docType,
            @RequestParam("file") MultipartFile file) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        return storageService.storeDocument(userId, assetId, docType, file);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadDocument(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        DocumentFile meta = storageService.getDocumentMeta(userId, id);
        Resource resource = storageService.loadAsResource(meta);

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        try {
            if (meta.getContentType() != null) {
                mediaType = MediaType.parseMediaType(meta.getContentType());
            }
        } catch (Exception ignored) {}

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + meta.getFileName() + "\"")
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> deleteDocument(HttpServletRequest request, @PathVariable Long id) {
        Long userId = (Long) request.getAttribute(AuthInterceptor.USER_ID_ATTR);
        storageService.deleteDocument(userId, id);
        return Map.of("message", "Document deleted", "id", id);
    }
}


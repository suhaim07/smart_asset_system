package com.smartasset.service;

import com.smartasset.model.Asset;
import com.smartasset.model.DocumentFile;
import com.smartasset.model.User;
import com.smartasset.repository.AssetRepository;
import com.smartasset.repository.DocumentFileRepository;
import com.smartasset.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageService {

    private final Path uploadRoot;
    private final DocumentFileRepository documentRepository;
    private final AssetRepository assetRepository;
    private final UserRepository userRepository;

    public FileStorageService(
            @Value("${app.upload.dir:./uploads}") String uploadDir,
            DocumentFileRepository documentRepository,
            AssetRepository assetRepository,
            UserRepository userRepository) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.documentRepository = documentRepository;
        this.assetRepository = assetRepository;
        this.userRepository = userRepository;
        try {
            Files.createDirectories(this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory", e);
        }
    }

    public DocumentFile storeDocument(Long userId, Long assetId, String docType, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please select a file to upload.");
        }
        Asset asset = assetRepository.findByIdAndUserId(assetId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Asset not found."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));

        String originalName = file.getOriginalFilename() != null ? Paths.get(file.getOriginalFilename()).getFileName().toString() : "document";
        String storedName = UUID.randomUUID() + "_" + originalName.replaceAll("[^a-zA-Z0-9._-]", "_");

        try {
            Path target = this.uploadRoot.resolve(storedName);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store file.");
        }

        DocumentFile doc = new DocumentFile();
        doc.setUser(user);
        doc.setAsset(asset);
        doc.setDocType(docType != null && !docType.isBlank() ? docType : "PURCHASE_BILL");
        doc.setFileName(originalName);
        doc.setStoredName(storedName);
        doc.setContentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream");
        doc.setFileSize(file.getSize());
        return documentRepository.save(doc);
    }

    public List<DocumentFile> listAssetDocuments(Long userId, Long assetId) {
        return documentRepository.findByAsset_IdAndUser_IdOrderByUploadedAtDesc(assetId, userId);
    }

    public List<DocumentFile> listUserDocuments(Long userId) {
        return documentRepository.findByUser_IdOrderByUploadedAtDesc(userId);
    }

    public DocumentFile getDocumentMeta(Long userId, Long docId) {
        return documentRepository.findByIdAndUser_Id(docId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found."));
    }

    public Resource loadAsResource(DocumentFile doc) {
        try {
            Path filePath = uploadRoot.resolve(doc.getStoredName()).normalize();
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document file missing from disk.");
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Could not read document.");
        }
    }

    public void deleteDocument(Long userId, Long docId) {
        DocumentFile doc = getDocumentMeta(userId, docId);
        try {
            Files.deleteIfExists(uploadRoot.resolve(doc.getStoredName()).normalize());
        } catch (IOException ignored) {}
        documentRepository.delete(doc);
    }
}


package com.carmapilo.imagestorage.controller;

import com.carmapilo.imagestorage.dto.ImageResponse;
import com.carmapilo.imagestorage.entity.ImageMetadata;
import com.carmapilo.imagestorage.service.ImageService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/images")
@CrossOrigin(origins = {"http://localhost:3000"}) // Add your Vercel URL later
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(@RequestParam("file") MultipartFile file) {
        try {
            ImageMetadata metadata = imageService.uploadImage(file);
            ImageResponse response = mapToResponse(metadata);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Failed to upload image: " + e.getMessage());
        }
    }

    @GetMapping
    public ResponseEntity<List<ImageResponse>> getAllImages() {
        List<ImageMetadata> images = imageService.getAllImages();
        List<ImageResponse> responses = images.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getImageById(@PathVariable Long id) {
        try {
            ImageMetadata metadata = imageService.getImageById(id);
            ImageResponse response = mapToResponse(metadata);
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteImage(@PathVariable Long id) {
        try {
            imageService.deleteImage(id);
            return ResponseEntity.ok("Image deleted successfully");
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    private ImageResponse mapToResponse(ImageMetadata metadata) {
        return new ImageResponse(
                metadata.getId(),
                metadata.getFileName(),
                metadata.getS3Url(),
                metadata.getFileSize(),
                metadata.getContentType(),
                metadata.getUploadedAt()
        );
    }
}
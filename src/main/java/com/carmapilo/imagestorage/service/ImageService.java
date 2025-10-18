package com.carmapilo.imagestorage.service;

import com.carmapilo.imagestorage.entity.ImageMetadata;
import com.carmapilo.imagestorage.repository.ImageMetadataRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class ImageService {

    private final S3Service s3Service;
    private final ImageMetadataRepository imageRepository;

    public ImageService(S3Service s3Service, ImageMetadataRepository imageRepository) {
        this.s3Service = s3Service;
        this.imageRepository = imageRepository;
    }

    @Transactional
    public ImageMetadata uploadImage(MultipartFile file) throws IOException {
        // Validate file
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File is empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("File must be an image");
        }

        String s3Key = null;
        try {
            // Upload to S3
            s3Key = s3Service.uploadFile(file);
            String s3Url = s3Service.generatePresignedUrl(s3Key);

            // Save metadata to database
            ImageMetadata metadata = new ImageMetadata();
            metadata.setFileName(file.getOriginalFilename());
            metadata.setS3Key(s3Key);
            metadata.setS3Url(s3Url);
            metadata.setFileSize(file.getSize());
            metadata.setContentType(contentType);

            return imageRepository.save(metadata);
        } catch (Exception e) {
            // Rollback S3 upload if database save fails
            if (s3Key != null) {
                s3Service.deleteFile(s3Key);
            }
            throw e;
        }
    }

    public List<ImageMetadata> getAllImages() {
        List<ImageMetadata> images = imageRepository.findAllByOrderByUploadedAtDesc();

        // Refresh presigned URLs (they expire)
        images.forEach(image -> {
            String freshUrl = s3Service.generatePresignedUrl(image.getS3Key());
            image.setS3Url(freshUrl);
        });

        return images;
    }

    public ImageMetadata getImageById(Long id) {
        ImageMetadata image = imageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));

        // Refresh presigned URL
        String freshUrl = s3Service.generatePresignedUrl(image.getS3Key());
        image.setS3Url(freshUrl);

        return image;
    }

    @Transactional
    public void deleteImage(Long id) {
        ImageMetadata image = imageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Image not found with id: " + id));

        // Delete from S3
        s3Service.deleteFile(image.getS3Key());

        // Delete from database
        imageRepository.deleteById(id);
    }
}
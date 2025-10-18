package com.carmapilo.imagestorage.repository;

import com.carmapilo.imagestorage.entity.ImageMetadata;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ImageMetadataRepository extends JpaRepository<ImageMetadata, Long> {

    Optional<ImageMetadata> findByFileName(String fileName);

    List<ImageMetadata> findAllByOrderByUploadedAtDesc();

    List<ImageMetadata> findByUploadedAtBetween(LocalDateTime start, LocalDateTime end);

    boolean existsByS3Key(String s3Key);
}
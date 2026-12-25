package com.cinematography.adminapi.cinematography.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import com.cinematography.adminapi.cinematography.controller.AdminRepositoriesBundle;
import com.cinematography.adminapi.cinematography.dtos.BannerDetails;
import com.cinematography.adminapi.cinematography.entities.BannerValue;
import com.cinematography.core.constants.CommonResponseCodes;

import io.micrometer.observation.annotation.Observed;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class BannerDetailsService {
    public final AdminRepositoriesBundle adminRepositoriesBundle;
    @Value("${banner.upload.directory}")
    private String uploadDirectory;

    @Observed
    @Transactional
    public BannerValue registerBanner(BannerValue value) {
        return registerBanner(value, null);
    }

    @Observed
    @Transactional
    public BannerValue registerBanner(BannerValue value, MultipartFile file) {
        value.setBannerType(normalize(value.getBannerType()));
        value.setCreatedAt(LocalDateTime.now());
        value.setCreatedBy(validateUsername(value.getCreatedBy(), "createdBy"));
        value.setModifiedAt(null);
        value.setModifiedBy(null);
        if (value.getActive() == null)
            value.setActive(true);
        value.setFileName(null);
        value.setFilePath(null);
        value.setFileSize(null);
        value.setContentType(null);
        if ("IMAGE".equals(value.getBannerType())) {
            value.setBackgroundColor(null);
            value.setTextColor(null);
            storeImage(value, file);
        } else if (file != null)
            throw new IllegalArgumentException("image: TEXT banners cannot contain an image");
        return adminRepositoriesBundle.bannerDetailsRepository.save(value);
    }

    @Observed
    @Transactional(readOnly = true)
    public List<BannerDetails> getBannerDetails(String bannerType) {
        return adminRepositoriesBundle.bannerDetailsRepository
                .findByBannerTypeOrderByBannerIdDesc(normalize(bannerType))
                .stream().map(this::convertToBannerDetails).toList();
    }

    @Observed
    @Transactional
    public BannerDetails updateBanner(Long id, BannerValue changes) {
        return updateBanner(id, changes, null);
    }

    @Observed
    @Transactional
    public BannerDetails updateBanner(Long id, BannerValue changes, MultipartFile file) {
        BannerValue value = findBanner(id);
        if (!value.getBannerType().equals(normalize(changes.getBannerType())))
            throw new IllegalArgumentException("bannerType: Banner type cannot be changed");
        boolean text = "TEXT".equals(value.getBannerType());
        value.setTitle(changes.getTitle());
        value.setSubtitle(changes.getSubtitle());
        value.setAltText(changes.getAltText());
        value.setBackgroundColor(text ? changes.getBackgroundColor() : null);
        value.setTextColor(text ? changes.getTextColor() : null);
        value.setStartsAt(changes.getStartsAt());
        value.setEndsAt(changes.getEndsAt());
        value.setModifiedAt(LocalDateTime.now());
        value.setModifiedBy(validateUsername(changes.getModifiedBy(), "modifiedBy"));
        if (text && file != null)
            throw new IllegalArgumentException("image: TEXT banners cannot contain an image");
        if (!text && file != null)
            storeImage(value, file);
        if (!text && value.getFilePath() == null)
            throw new IllegalArgumentException("image: Image is required");
        return convertToBannerDetails(adminRepositoriesBundle.bannerDetailsRepository.save(value));
    }

    @Observed
    @Transactional
    public BannerDetails deactivateBanner(Long id, String modifiedBy) {
        BannerValue value = findBanner(id);
        value.setActive(false);
        value.setModifiedAt(LocalDateTime.now());
        value.setModifiedBy(validateUsername(modifiedBy, "modifiedBy"));
        return convertToBannerDetails(adminRepositoriesBundle.bannerDetailsRepository.save(value));
    }

    @Observed
    @Transactional(readOnly = true)
    public List<BannerDetails> getLatestNews() {
        return adminRepositoriesBundle.bannerDetailsRepository.findLatestNews(LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID))
                .stream().map(v -> {
                    BannerDetails d = convertToBannerDetails(v);
                    d.setCreatedOn(null);
                    d.setCreatedBy(null);
                    d.setModifiedOn(null);
                    d.setModifiedBy(null);
                    if (d.getImageUrl() != null)
                        d.setImageUrl("/api/public/banners/" + v.getBannerId() + "/image");
                    return d;
                }).toList();
    }

    public BannerDetails convertToBannerDetails(BannerValue v) {
        boolean text = "TEXT".equals(v.getBannerType());
        return BannerDetails.builder().bannerId(String.valueOf(v.getBannerId())).bannerType(v.getBannerType())
                .title(v.getTitle()).subtitle(v.getSubtitle()).altText(v.getAltText()).active(v.getActive())
                .backgroundColor(text ? v.getBackgroundColor() : null).textColor(text ? v.getTextColor() : null)
                .fileName(v.getFileName()).fileSize(v.getFileSize()).contentType(v.getContentType())
                .imageUrl(!text && v.getFilePath() != null ? "/admin/users/admin/banners/" + v.getBannerId() + "/image"
                        : null)
                .startsAt(v.getStartsAt() == null ? null : v.getStartsAt().toString())
                .endsAt(v.getEndsAt() == null ? null : v.getEndsAt().toString())
                .createdBy(v.getCreatedBy())
                .createdOn(v.getCreatedAt() == null ? null : v.getCreatedAt().toString())
                .modifiedBy(v.getModifiedBy())
                .modifiedOn(v.getModifiedAt() == null ? null : v.getModifiedAt().toString()).build();
    }

    private String validateUsername(String username, String fieldName) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(fieldName + ": Username is required");
        }
        return username.trim();
    }

    private String normalize(String type) {
        String t = type == null ? "TEXT" : type.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("TEXT", "IMAGE").contains(t))
            throw new IllegalArgumentException("bannerType: Banner type must be TEXT or IMAGE");
        return t;
    }

    private BannerValue findBanner(Long id) {
        return adminRepositoriesBundle.bannerDetailsRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Banner not found"));
    }

    private void storeImage(BannerValue value, MultipartFile file) {
        if (file == null || file.isEmpty())
            throw new IllegalArgumentException("image: Image is required");
        if (file.getSize() > 10L * 1024 * 1024)
            throw new IllegalArgumentException("image: Maximum image size is 10 MB");
        Path target = null;
        try {
            String format;
            try (var input = file.getInputStream(); ImageInputStream stream = ImageIO.createImageInputStream(input)) {
                if (stream == null)
                    throw new IllegalArgumentException("image: Invalid image");
                Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext())
                    throw new IllegalArgumentException("image: Invalid image");
                ImageReader reader = readers.next();
                try {
                    reader.setInput(stream);
                    format = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (!Set.of("jpeg", "jpg", "png").contains(format))
                        throw new IllegalArgumentException("image: Only PNG and JPEG are supported");
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > 25000000L)
                        throw new IllegalArgumentException("image: Image dimensions are too large");
                    reader.read(0);
                } finally {
                    reader.dispose();
                }
            }
            boolean png = format.equals("png");
            Path root = Files.createDirectories(bannerUploadDirectory()).toRealPath();
            target = root.resolve(UUID.randomUUID() + (png ? ".png" : ".jpg"));
            try (var input = file.getInputStream()) {
                Files.copy(input, target);
            }
            Path saved = target;
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED)
                        deleteQuietly(saved);
                }
            });
            String original = Objects.toString(file.getOriginalFilename(), "image").replace('\\', '/');
            original = original.substring(original.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}]", "_");
            value.setFileName(original.length() > 255 ? original.substring(0, 255) : original);
            value.setFilePath(target.toString());
            value.setFileSize(file.getSize());
            value.setContentType(png ? "image/png" : "image/jpeg");
            // Retain previous files for rollback/recovery; clean unreferenced files
            // separately.
        } catch (IOException ex) {
            if (target != null)
                deleteQuietly(target);
            throw new UncheckedIOException("Unable to store image", ex);
        } catch (RuntimeException ex) {
            if (target != null)
                deleteQuietly(target);
            throw ex;
        }
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Unable to clean banner upload", ex);
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Resource> viewImage(Long id, boolean publicAccess) {
        BannerValue v = publicAccess ? adminRepositoriesBundle.bannerDetailsRepository
                .findPublicBannerImage(id, LocalDateTime.now(CommonResponseCodes.INDIA_ZONE_ID)).orElseThrow(NoSuchElementException::new)
                : findBanner(id);
        if (!"IMAGE".equals(v.getBannerType()) || v.getFilePath() == null
                || !Set.of("image/png", "image/jpeg").contains(Objects.toString(v.getContentType(), "")))
            throw new NoSuchElementException();
        try {
            Path root = Files.createDirectories(bannerUploadDirectory()).toRealPath();
            Path path = Path.of(v.getFilePath()).toRealPath();
            if (!path.startsWith(root) || !Files.isRegularFile(path) || !Files.isReadable(path))
                throw new NoSuchElementException();
            return ResponseEntity.ok().contentType(MediaType.parseMediaType(v.getContentType()))
                    .contentLength(Files.size(path))
                    .cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff")
                    .body(new FileSystemResource(path));
        } catch (IOException ex) {
            throw new NoSuchElementException("Image not found");
        }
    }

    private Path bannerUploadDirectory() {
        return Path.of(uploadDirectory).resolve("banner");
    }
}

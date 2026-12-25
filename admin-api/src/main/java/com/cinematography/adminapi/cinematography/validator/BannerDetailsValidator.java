package com.cinematography.adminapi.cinematography.validator;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.validation.Errors;
import org.springframework.validation.Validator;
import org.springframework.web.multipart.MultipartFile;
import com.cinematography.adminapi.cinematography.dtos.BannerDetails;
import com.cinematography.core.constants.CommonResponseCodes;

@Component
public class BannerDetailsValidator implements Validator {
    @Override
    public boolean supports(Class<?> type) {
        return BannerDetails.class.isAssignableFrom(type);
    }

    @Override
    public void validate(Object target, Errors errors) {
        BannerDetails d = (BannerDetails) target;
        String type = d.getBannerType() == null ? "" : d.getBannerType().trim().toUpperCase(Locale.ROOT);
        d.setBannerType(type);
        if (!Set.of("TEXT", "IMAGE", "JFIF").contains(type))
            reject(errors, "bannerType", "Banner type must be TEXT or IMAGE or JFIF");
        field(errors, "title", d.getTitle(), 200, false);
        field(errors, "subtitle", d.getSubtitle(), 1000, false);
        field(errors, "altText", d.getAltText(), 250, false);
        if (d.getActive() == null)
            reject(errors, "active", "Active status is required");
        if ("TEXT".equals(type)) {
            color(errors, "backgroundColor", d.getBackgroundColor());
            color(errors, "textColor", d.getTextColor());
        } else if ("IMAGE".equals(type)) {
            d.setBackgroundColor(null);
            d.setTextColor(null);
        }
        LocalDateTime start = date(errors, "startsAt", d.getStartsAt());
        LocalDateTime end = date(errors, "endsAt", d.getEndsAt());
        if (start != null && end != null && end.isBefore(start))
            reject(errors, "endsAt", "End date must not be before start date");
    }

    public void validate(BannerDetails d, MultipartFile file, boolean update, Errors errors) {
        validate(d, errors);
        if ("TEXT".equals(d.getBannerType())) {
            if (file != null)
                fileError(errors, "Image upload is not allowed for TEXT banner");
            return;
        }
        if (!"IMAGE".equals(d.getBannerType()))
            return;
        if (file == null) {
            if (!update)
                fileError(errors, "Banner image is required");
            return;
        }
        if (file.isEmpty()) {
            fileError(errors, "Uploaded image must not be empty");
            return;
        }
        if (file.getSize() > 10L * 1024 * 1024)
            fileError(errors, "Maximum image size is 10 MB");
        String mime = file.getContentType();
        if (mime == null || !Set.of("image/png", "image/jpeg", "image/jfif", "image/x-jfif")
                .contains(mime.toLowerCase(Locale.ROOT)))
            fileError(errors, "Only PNG and JPEG and JFIF images are allowed");
        String name = file.getOriginalFilename();
        if (!StringUtils.hasText(name)) {
            fileError(errors, "Image file name is required");
            return;
        }
        if (name.length() > 255)
            fileError(errors, "File name should not exceed 255 characters");
        String ext = StringUtils.getFilenameExtension(name);
        if (ext == null || !Set.of("jpg", "jpeg", "png", "jfif").contains(ext.toLowerCase(Locale.ROOT)))
            fileError(errors, "Only JPG, JPEG and PNG and JPEG files are allowed");
    }

    private void field(Errors e, String name, String value, int max, boolean required) {
        if (required && !StringUtils.hasText(value))
            reject(e, name, name + " is required");
        else if (value != null && value.length() > max)
            reject(e, name, name + " should not exceed " + max + " characters");
    }

    private void color(Errors e, String name, String value) {
        if (!StringUtils.hasText(value))
            reject(e, name, name + " is required");
        else if (!value.matches("#[0-9a-fA-F]{6}"))
            reject(e, name, "Use a six-digit hex colour");
    }

    private LocalDateTime date(Errors e, String name, String value) {

        if (!StringUtils.hasText(value)) {
            return null;
        }

        try {
            return OffsetDateTime.parse(value)
                    .atZoneSameInstant(CommonResponseCodes.INDIA_ZONE_ID)
                    .toLocalDateTime();

        } catch (DateTimeException ex) {

            reject(e, name,
                    "Invalid date format. Please provide ISO date with timezone");

            return null;
        }
    }

    private void reject(Errors e, String name, String message) {
        e.rejectValue(name, name + ".invalid", message);
    }

    private void fileError(Errors e, String message) {
        e.reject("file.invalid", "file: " + message);
    }
}

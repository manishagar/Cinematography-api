package com.cinematography.adminapi.cinematography.entities;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "Banners")
public class BannerValue extends AuditValue {

        @Id
        @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "banner_id_seq_gen")
       @SequenceGenerator(name = "banner_id_seq_gen", sequenceName = "banner_id_seq", allocationSize = 1, initialValue = 1)
        @Column(name = "banner_id", unique = true)

        private Long bannerId;

        @Column(name = "banner_type", nullable = false, length = 5)
        private String bannerType;

        @Column(name = "title", nullable = false, length = 200)
        private String title;

        @Column(name = "subtitle", length = 1000)
        private String subtitle;

        @Column(name = "alt_text", length = 250)
        private String altText;

        @Column(name = "background_color", length = 7)
        private String backgroundColor;

        @Column(name = "text_color", length = 7)
        private String textColor;

        @Column(name = "file_name", length = 255)
        private String fileName;
        @Column(name = "file_path", length = 1000)
        private String filePath;
        @Column(name = "file_size")
        private Long fileSize;
        @Column(name = "content_type", length = 100)
        private String contentType;

        @Column(name = "starts_at")
        private LocalDateTime startsAt;

        @Column(name = "ends_at")
        private LocalDateTime endsAt;

        @Column(name = "active", nullable = false)
        @Builder.Default
        private Boolean active = true;
}
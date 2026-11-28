package com.cinematography.adminapi.cinematography.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data 
@EqualsAndHashCode (callSuper = true)
@Builder 
@AllArgsConstructor 
@NoArgsConstructor
@Entity
@Table(name = "Banner_Images")
public class BannerImageValue extends AuditValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "image_id")
    private Long imageId;

    @Column(
            name = "banner_id",
            nullable = false)
    private Long bannerId;

    @Column(
            name = "file_name",
            nullable = false,
            length = 255)
    private String fileName;

    @Column(
            name = "file_path",
            nullable = false,
            length = 1000)
    private String filePath;

    @Column(
            name = "file_size",
            nullable = false)
    private Long fileSize;

    @Column(
            name = "content_type",
            nullable = false,
            length = 100)
    private String contentType;

    @Column(
            name = "image_type",
            nullable = false,
            length = 10)
    private String imageType;

    @Column(
            name = "status",
            nullable = false)
    private Boolean status = true;
}

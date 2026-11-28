package com.cinematography.adminapi.cinematography.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BannerImageDetails {

    private String imageId;

    private String bannerId;

    private String fileName;

    private Long fileSize;

    private String contentType;

    private String imageType;

    private Boolean status;

    private String createdBy;

    private String createdOn;

    private String modifiedBy;

    private String modifiedOn;
}
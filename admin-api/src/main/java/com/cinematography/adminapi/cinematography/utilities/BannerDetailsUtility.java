package com.cinematography.adminapi.cinematography.utilities;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ObjectUtils;

import com.cinematography.adminapi.cinematography.dtos.BannerDetails;
import com.cinematography.adminapi.cinematography.entities.BannerValue;

@Component 
public class BannerDetailsUtility {

    public BannerValue getBannerDetailsValue(BannerDetails bannerDetails) {
        BannerValue bannerValue = new BannerValue();
        if(ObjectUtils.isEmpty(bannerDetails.getBannerId())) {
            bannerValue.setCreatedAt(LocalDateTime.now(ZoneId.systemDefault()));
            bannerDetails.setModifiedBy(null);
            bannerDetails.setModifiedOn(null);
        }

        BeanUtils.copyProperties(bannerDetails, bannerValue);

        return bannerValue;



    }
    
}

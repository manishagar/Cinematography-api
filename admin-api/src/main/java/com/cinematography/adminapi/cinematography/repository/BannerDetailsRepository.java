package com.cinematography.adminapi.cinematography.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.cinematography.adminapi.cinematography.entities.BannerValue;

public interface BannerDetailsRepository extends JpaRepository<BannerValue, Long>{
    
}

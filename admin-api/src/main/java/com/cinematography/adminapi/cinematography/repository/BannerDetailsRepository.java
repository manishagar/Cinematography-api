package com.cinematography.adminapi.cinematography.repository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.cinematography.adminapi.cinematography.entities.BannerValue;
public interface BannerDetailsRepository extends JpaRepository<BannerValue, Long> {
    List<BannerValue> findByBannerTypeOrderByBannerIdDesc(String bannerType);
    @Query("""
        SELECT b FROM BannerValue b WHERE b.bannerType IN ('TEXT','IMAGE') AND b.active = true
        AND (b.startsAt IS NULL OR b.startsAt <= :now) AND (b.endsAt IS NULL OR b.endsAt >= :now)
        AND (b.bannerType = 'TEXT' OR b.filePath IS NOT NULL) ORDER BY b.bannerId DESC
        """)
    List<BannerValue> findLatestNews(@Param("now") LocalDateTime now);
    @Query("""
        SELECT b FROM BannerValue b WHERE b.bannerId = :bannerId AND b.bannerType = 'IMAGE'
        AND b.active = true AND b.filePath IS NOT NULL AND (b.startsAt IS NULL OR b.startsAt <= :now)
        AND (b.endsAt IS NULL OR b.endsAt >= :now)
        """)
    Optional<BannerValue> findPublicBannerImage(@Param("bannerId") Long bannerId, @Param("now") LocalDateTime now);
}

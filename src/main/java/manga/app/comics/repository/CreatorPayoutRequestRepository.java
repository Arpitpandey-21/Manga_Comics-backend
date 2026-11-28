package manga.app.comics.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import manga.app.comics.entity.CreatorPayoutRequestEntity;
import manga.app.comics.entity.PayoutStatus;

public interface CreatorPayoutRequestRepository extends JpaRepository<CreatorPayoutRequestEntity, Long> {
    boolean existsByCreatorUserIdAndStatus(Long creatorUserId, PayoutStatus status);

    List<CreatorPayoutRequestEntity> findByCreatorUserIdOrderByCreatedAtDesc(Long creatorUserId);

    List<CreatorPayoutRequestEntity> findByStatusOrderByCreatedAtDesc(PayoutStatus status);

    long countByStatus(PayoutStatus status);

    @Query("SELECT COALESCE(SUM(p.amountPaise), 0) FROM CreatorPayoutRequestEntity p WHERE p.creatorUserId = :creatorUserId AND p.status = :status")
    long sumAmountPaiseByCreatorUserIdAndStatus(
            @Param("creatorUserId") Long creatorUserId,
            @Param("status") PayoutStatus status);

    @Query("SELECT COALESCE(SUM(p.amountPaise), 0) FROM CreatorPayoutRequestEntity p WHERE p.status = :status")
    long sumAmountPaiseByStatus(@Param("status") PayoutStatus status);
}

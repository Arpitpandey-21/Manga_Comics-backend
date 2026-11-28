package manga.app.comics.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import manga.app.comics.entity.ManualPaymentRequestEntity;
import manga.app.comics.entity.PaymentRequestStatus;

public interface ManualPaymentRequestRepository extends JpaRepository<ManualPaymentRequestEntity, Long> {
    boolean existsByUserIdAndMangaIdAndStatus(Long userId, Long mangaId, PaymentRequestStatus status);

    Optional<ManualPaymentRequestEntity> findFirstByUserIdAndMangaIdAndStatusOrderByCreatedAtDesc(
            Long userId, Long mangaId, PaymentRequestStatus status);

    Optional<ManualPaymentRequestEntity> findFirstByUserIdAndMangaIdOrderByCreatedAtDesc(
            Long userId, Long mangaId);

    List<ManualPaymentRequestEntity> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ManualPaymentRequestEntity> findByStatusOrderByCreatedAtDesc(PaymentRequestStatus status);

    long countByStatus(PaymentRequestStatus status);
}

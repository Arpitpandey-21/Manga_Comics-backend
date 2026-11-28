package manga.app.comics.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import manga.app.comics.entity.AppPaymentConfigEntity;

public interface AppPaymentConfigRepository extends JpaRepository<AppPaymentConfigEntity, Long> {
}

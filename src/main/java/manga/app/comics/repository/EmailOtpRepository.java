package manga.app.comics.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import manga.app.comics.entity.EmailOtpEntity;

public interface EmailOtpRepository extends JpaRepository<EmailOtpEntity,Long>{
    Optional<EmailOtpEntity> findTopByEmailOrderByIdDesc(String email);
}

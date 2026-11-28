package manga.app.comics.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import manga.app.comics.entity.MangaEntity;

public interface MangaRepository extends JpaRepository<MangaEntity, Long> {
    List<MangaEntity> findAllByOrderByCreatedAtDesc();

    List<MangaEntity> findByCreatorUsernameOrderByCreatedAtDesc(String creatorUsername);
}

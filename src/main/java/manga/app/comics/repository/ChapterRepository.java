package manga.app.comics.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import manga.app.comics.entity.ChapterEntity;

public interface ChapterRepository extends JpaRepository<ChapterEntity, Long> {
    List<ChapterEntity> findByMangaIdOrderByChapterNumberAsc(Long mangaId);

    long countByMangaId(Long mangaId);

    @Query("SELECT c.manga.id, COUNT(c) FROM ChapterEntity c WHERE c.manga.id IN :mangaIds GROUP BY c.manga.id")
    List<Object[]> countChaptersByMangaIds(@Param("mangaIds") List<Long> mangaIds);
}


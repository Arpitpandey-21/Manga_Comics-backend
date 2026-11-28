package manga.app.comics.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import manga.app.comics.entity.UserMangaUnlockEntity;

public interface UserMangaUnlockRepository extends JpaRepository<UserMangaUnlockEntity, Long> {
    boolean existsByUserIdAndMangaId(Long userId, Long mangaId);

    long countByCreatorUserId(Long creatorUserId);

    @Query("SELECT COALESCE(SUM(u.grossAmountPaise), 0) FROM UserMangaUnlockEntity u WHERE u.creatorUserId = :creatorUserId")
    long sumGrossPaiseByCreatorUserId(@Param("creatorUserId") Long creatorUserId);

    @Query("SELECT COALESCE(SUM(u.creatorSharePaise), 0) FROM UserMangaUnlockEntity u WHERE u.creatorUserId = :creatorUserId")
    long sumCreatorSharePaiseByCreatorUserId(@Param("creatorUserId") Long creatorUserId);

    @Query("SELECT COALESCE(SUM(u.grossAmountPaise), 0) FROM UserMangaUnlockEntity u")
    long sumTotalGrossPaise();

    @Query("SELECT COALESCE(SUM(u.platformSharePaise), 0) FROM UserMangaUnlockEntity u")
    long sumTotalPlatformSharePaise();

    @Query("SELECT COALESCE(SUM(u.creatorSharePaise), 0) FROM UserMangaUnlockEntity u")
    long sumTotalCreatorSharePaise();

    @Query("SELECT u.mangaId, COUNT(u), COALESCE(SUM(u.grossAmountPaise), 0), COALESCE(SUM(u.creatorSharePaise), 0) "
            + "FROM UserMangaUnlockEntity u WHERE u.mangaId IN :mangaIds GROUP BY u.mangaId")
    List<Object[]> aggregateStatsByMangaIds(@Param("mangaIds") List<Long> mangaIds);
}

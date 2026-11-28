package manga.app.comics.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import manga.app.comics.entity.UserEntity;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByEmailIgnoreCase(String email);

    List<UserEntity> findByEmailIn(Collection<String> emails);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    long countByEnabledTrue();

    long countByRoleIgnoreCase(String role);

    long countByLastActiveAtGreaterThanEqual(LocalDateTime since);

    @Modifying
    @Query("UPDATE UserEntity u SET u.lastActiveAt = :now WHERE LOWER(u.email) = LOWER(:email) AND (u.lastActiveAt IS NULL OR u.lastActiveAt < :cutoff)")
    int touchLastActiveAt(@Param("email") String email, @Param("now") LocalDateTime now, @Param("cutoff") LocalDateTime cutoff);
}

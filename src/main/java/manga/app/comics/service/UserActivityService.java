package manga.app.comics.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import manga.app.comics.repository.UserRepository;

@Service
public class UserActivityService {

    private static final long THROTTLE_MINUTES = 5L;

    private final UserRepository userRepository;

    public UserActivityService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public void touchLastActiveIfStale(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime cutoff = now.minusMinutes(THROTTLE_MINUTES);
        userRepository.touchLastActiveAt(email.trim(), now, cutoff);
    }
}

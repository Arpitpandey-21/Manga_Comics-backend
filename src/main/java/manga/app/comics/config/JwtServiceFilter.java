package manga.app.comics.config;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import manga.app.comics.service.JwtService;
import manga.app.comics.service.UserActivityService;
@Component
public class JwtServiceFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UserActivityService userActivityService;
    public JwtServiceFilter(JwtService jwtService, UserActivityService userActivityService) {
        this.jwtService = jwtService;
        this.userActivityService = userActivityService;
    }
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = authHeader.substring(7).trim();
        try {
            if (!token.isEmpty()
                    && jwtService.isTokenValid(token)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                String email = jwtService.extractSubject(token);
                String role = jwtService.extractRole(token);
                List<SimpleGrantedAuthority> authorities = List.of();
                if (role != null && !role.isBlank()) {
                    String normalizedRole = role.trim().toUpperCase();
                    if (!normalizedRole.startsWith("ROLE_")) {
                        normalizedRole = "ROLE_" + normalizedRole;
                    }
                    authorities = List.of(new SimpleGrantedAuthority(normalizedRole));
                }
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(email, null, authorities);
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authToken);
                try {
                    userActivityService.touchLastActiveIfStale(email);
                } catch (Exception ignored) {
                    // Never fail request authentication if activity touch encounters an issue
                }
            }
        } catch (Exception ignored) {
            // Invalid/expired token aane par context clear rakhta h taaki public GET routes na tuten
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
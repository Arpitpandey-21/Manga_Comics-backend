package manga.app.comics.dto;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class RegistrationResponse {
    private String username;
    private String email;
    private String message;
    private String role;

    public RegistrationResponse() {
    }

    public RegistrationResponse(String username, String email, String role, String message) {
        this.username = username;
        this.email = email;
        this.message = message;
        this.role = role;
    }
}

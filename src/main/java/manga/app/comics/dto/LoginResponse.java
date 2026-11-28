package manga.app.comics.dto;

import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class LoginResponse {
    private String accessToken;
    private String tokenType = "Bearer";
    private String email;
    private String message;
    private String username;
    private String role;

    public LoginResponse() {
    }

    public LoginResponse(String email, String message, String username, String tokenType, String role) {
        this.email = email;
        this.message = message;
        this.username = username;
        this.tokenType = tokenType;
        this.role = role;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public void setJwtToken(String token) {
        this.accessToken = token;
    }
}

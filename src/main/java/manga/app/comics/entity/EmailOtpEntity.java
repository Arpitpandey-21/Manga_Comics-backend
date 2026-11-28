package manga.app.comics.entity;

import java.time.LocalDateTime;

import jakarta.annotation.Generated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity 
@Table(name = "email_otps")
public class EmailOtpEntity {
   @Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
   private Long id;
   @Column(nullable = false)
   private String email;
   @Column(nullable = false)
   private String otpHash;
   @Column(nullable = false)
   private LocalDateTime expiryDate;
   @Column(nullable = false)
   private Boolean verified = false;
   @Column(nullable = false)
   private Integer attempts;
   public EmailOtpEntity()
   {
    
   }
   public Long getId() {
    return id;
   }
   public void setId(Long id) {
    this.id = id;
   }
   public String getEmail() {
    return email;
   }
   public void setEmail(String email) {
    this.email = email;
   }
   public String getOtpHash() {
    return otpHash;
   }
   public void setOtpHash(String otpHash) {
    this.otpHash = otpHash;
   }
   public LocalDateTime getExpiryDate() {
    return expiryDate;
   }
   public void setExpiryDate(LocalDateTime expiryDate) {
    this.expiryDate = expiryDate;
   }
   public Boolean getVerified() {
    return verified;
   }
   public void setVerified(Boolean verified) {
    this.verified = verified;
   }
   public Integer getAttempts() {
    return attempts;
   }
   public void setAttempts(Integer attempts) {
    this.attempts = attempts;
   } 
}

package manga.app.comics.dto;

public class RejectPaymentRequest {

    private String reason;

    public RejectPaymentRequest() {
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}

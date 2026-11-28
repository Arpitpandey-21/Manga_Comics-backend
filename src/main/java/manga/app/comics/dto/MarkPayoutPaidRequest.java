package manga.app.comics.dto;

public class MarkPayoutPaidRequest {

    private String payoutUtr;
    private String note;

    public MarkPayoutPaidRequest() {
    }

    public String getPayoutUtr() {
        return payoutUtr;
    }

    public void setPayoutUtr(String payoutUtr) {
        this.payoutUtr = payoutUtr;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}

package demo.model;

/**
 * 결제 요청 정보 DTO.
 */
public class PaymentRequest {
    private final String transactionId;
    private final Customer customer;
    private final String cardNo;       // 마스킹 대상
    private final long amount;         // 결제 금액 (원)
    private final String merchantName; // 가맹점명
    private final String merchantType; // 가맹점 유형

    private final String country;      // 결제 국가
    private final boolean isOnline;    // 온라인 결제 여부

    public PaymentRequest(String transactionId, Customer customer, String cardNo,
                          long amount, String merchantName, String merchantType,
                          String country, boolean isOnline) {
        this.transactionId = transactionId;
        this.customer = customer;
        this.cardNo = cardNo;
        this.amount = amount;
        this.merchantName = merchantName;
        this.merchantType = merchantType;
        this.country = country;
        this.isOnline = isOnline;
    }

    public String getTransactionId() { return transactionId; }
    public Customer getCustomer() { return customer; }
    public String getCardNo() { return cardNo; }
    public long getAmount() { return amount; }
    public String getMerchantName() { return merchantName; }
    public String getMerchantType() { return merchantType; }
    public String getCountry() { return country; }
    public boolean isOnline() { return isOnline; }

    public boolean isOverseas() {
        return !"KR".equals(country);
    }

    public boolean isHighAmount() {
        return amount >= 1_000_000; // 100만원 이상
    }

    @Override
    public String toString() {
        return "txId=" + transactionId + " card=" + cardNo + 
               " amount=" + amount + " merchant=" + merchantName + 
               " country=" + country + " online=" + isOnline;
    }
}

package demo.model;

/**
 * 고객 정보 DTO.
 * 이 정보 중 일부는 로그에 기록될 때 마스킹되어야 함.
 */
public class Customer {
    private final String customerId;
    private final String name;
    private final String phone;      // 마스킹 대상
    private final String residentNo; // 마스킹 대상
    private final String account;    // 마스킹 대상

    public Customer(String customerId, String name, String phone, String residentNo, String account) {
        this.customerId = customerId;
        this.name = name;
        this.phone = phone;
        this.residentNo = residentNo;
        this.account = account;
    }

    public String getCustomerId() { return customerId; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public String getResidentNo() { return residentNo; }
    public String getAccount() { return account; }

    @Override
    public String toString() {
        return "customerId=" + customerId + " name=" + name + 
               " phone=" + phone + " residentNo=" + residentNo + 
               " account=" + account;
    }
}

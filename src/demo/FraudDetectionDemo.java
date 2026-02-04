package demo;

import demo.logging.FraudEventLogger;
import demo.model.*;
import demo.service.FraudDetectionService;
import demo.service.FraudDetectionService.FraudResult;

import java.util.List;

/**
 * 금융권 카드 부정사용(Fraud) 탐지 데모.
 * 
 * 10명의 고객 데이터로 결제 시나리오를 실행하고,
 * 개인정보가 마스킹된 형태로 로그에 기록되는 것을 확인한다.
 * 
 * 시나리오:
 * - 8건: 정상 승인 (국내 일반 결제)
 * - 1건: 의심 거래 (해외 고액 결제)
 * - 1건: 차단 (고위험 가맹점 + 해외 + 고액)
 */
public class FraudDetectionDemo {

    public static void main(String[] args) {
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("    금융권 카드 부정사용(Fraud) 탐지 데모");
        System.out.println("    - 개인정보 마스킹 로깅 라이브러리 시연 -");
        System.out.println("═══════════════════════════════════════════════════════════════\n");

        FraudDetectionService service = new FraudDetectionService();
        FraudEventLogger logger = new FraudEventLogger();

        // 10명의 고객과 결제 요청 데이터
        List<PaymentRequest> requests = createTestData();

        System.out.println("▶ 총 " + requests.size() + "건의 결제 요청을 처리합니다.\n");

        int approved = 0, suspicious = 0, blocked = 0;

        for (PaymentRequest request : requests) {
            FraudResult result = service.process(request);
            logger.logFullProcess(result);

            switch (result.decision()) {
                case APPROVED -> approved++;
                case SUSPICIOUS -> suspicious++;
                case BLOCKED -> blocked++;
            }
        }

        System.out.println("\n═══════════════════════════════════════════════════════════════");
        System.out.println("    처리 결과 요약");
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("    승인: " + approved + "건");
        System.out.println("    의심: " + suspicious + "건 (모니터링 대상)");
        System.out.println("    차단: " + blocked + "건 (부정거래 차단)");
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("\n※ 위 로그에서 개인정보(카드번호, 전화번호, 주민번호, 계좌번호)가");
        System.out.println("  마스킹되어 출력된 것을 확인하세요!");
    }

    /**
     * 10명의 테스트 데이터 생성.
     */
    private static List<PaymentRequest> createTestData() {
        // 고객 데이터 (개인정보 포함)
        Customer c1 = new Customer("C001", "김철수", "010-1234-5678", "850101-1234567", "110-123-456789");
        Customer c2 = new Customer("C002", "이영희", "010-2345-6789", "900215-2345678", "120-234-567890");
        Customer c3 = new Customer("C003", "박민수", "010-3456-7890", "880520-1456789", "130-345-678901");
        Customer c4 = new Customer("C004", "최지영", "010-4567-8901", "920830-2567890", "140-456-789012");
        Customer c5 = new Customer("C005", "정대호", "010-5678-9012", "870315-1678901", "150-567-890123");
        Customer c6 = new Customer("C006", "한미래", "010-6789-0123", "950710-2789012", "160-678-901234");
        Customer c7 = new Customer("C007", "송태양", "010-7890-1234", "830925-1890123", "170-789-012345");
        Customer c8 = new Customer("C008", "윤서연", "010-8901-2345", "911105-2901234", "180-890-123456");
        // ⚠️ 의심 거래 고객
        Customer c9 = new Customer("C009", "강해외", "010-9012-3456", "860420-1012345", "190-901-234567");
        // ⚠️ 부정거래 차단 고객
        Customer c10 = new Customer("C010", "조위험", "010-0123-4567", "940625-2123456", "200-012-345678");

        return List.of(
            // 1~8: 정상 국내 결제
            new PaymentRequest("TX001", c1, "1234-5678-9012-3456", 50_000, "스타벅스 강남점", "CAFE", "KR", false),
            new PaymentRequest("TX002", c2, "2345-6789-0123-4567", 120_000, "이마트 잠실점", "RETAIL", "KR", false),
            new PaymentRequest("TX003", c3, "3456-7890-1234-5678", 35_000, "CGV 용산", "ENTERTAINMENT", "KR", false),
            new PaymentRequest("TX004", c4, "4567-8901-2345-6789", 89_000, "올리브영 홍대", "BEAUTY", "KR", false),
            new PaymentRequest("TX005", c5, "5678-9012-3456-7890", 250_000, "쿠팡", "ONLINE_RETAIL", "KR", true),
            new PaymentRequest("TX006", c6, "6789-0123-4567-8901", 15_000, "맥도날드 역삼점", "RESTAURANT", "KR", false),
            new PaymentRequest("TX007", c7, "7890-1234-5678-9012", 420_000, "신세계백화점", "DEPARTMENT", "KR", false),
            new PaymentRequest("TX008", c8, "8901-2345-6789-0123", 67_000, "넷플릭스", "STREAMING", "KR", true),

            // 9: 의심 거래 - 해외 고액 결제 (HIGH risk)
            new PaymentRequest("TX009", c9, "9012-3456-7890-1234", 2_500_000, "Amazon US", "ONLINE_RETAIL", "US", true),

            // 10: 부정거래 차단 - 고위험 가맹점 + 해외 + 고액 (CRITICAL risk)
            new PaymentRequest("TX010", c10, "0123-4567-8901-2345", 5_000_000, "CryptoExchange", "CRYPTO", "RU", true)
        );
    }
}

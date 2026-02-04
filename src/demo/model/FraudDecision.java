package demo.model;

/**
 * 부정거래 탐지 결정.
 */
public enum FraudDecision {
    APPROVED,   // 승인
    SUSPICIOUS, // 의심 (모니터링 대상)
    BLOCKED     // 차단
}

package demo.service;

import demo.model.*;

import java.util.Set;

/**
 * 부정거래 탐지 서비스.
 * 결제 요청을 분석하여 위험도와 결정을 반환한다.
 */
public class FraudDetectionService {

    // 고위험 가맹점 유형
    private static final Set<String> HIGH_RISK_MERCHANT_TYPES = Set.of(
            "GAMBLING", "CRYPTO", "ADULT", "OVERSEAS_REMITTANCE"
    );

    // 위험 국가
    private static final Set<String> HIGH_RISK_COUNTRIES = Set.of(
            "NG", "RU", "CN", "VN"  // 나이지리아, 러시아, 중국, 베트남
    );

    /**
     * 결제 요청을 분석하여 위험도를 반환.
     */
    public RiskLevel assessRisk(PaymentRequest request) {
        int riskScore = 0;

        // 1) 해외 결제
        if (request.isOverseas()) {
            riskScore += 2;
        }

        // 2) 고위험 국가
        if (HIGH_RISK_COUNTRIES.contains(request.getCountry())) {
            riskScore += 3;
        }

        // 3) 고액 결제 (100만원 이상)
        if (request.isHighAmount()) {
            riskScore += 2;
        }

        // 4) 고위험 가맹점
        if (HIGH_RISK_MERCHANT_TYPES.contains(request.getMerchantType())) {
            riskScore += 3;
        }

        // 5) 온라인 + 해외 조합
        if (request.isOnline() && request.isOverseas()) {
            riskScore += 1;
        }

        // 위험도 결정
        if (riskScore >= 6) return RiskLevel.CRITICAL;
        if (riskScore >= 4) return RiskLevel.HIGH;
        if (riskScore >= 2) return RiskLevel.MEDIUM;
        return RiskLevel.LOW;
    }

    /**
     * 위험도에 따른 최종 결정.
     */
    public FraudDecision decide(RiskLevel riskLevel) {
        return switch (riskLevel) {
            case LOW, MEDIUM -> FraudDecision.APPROVED;
            case HIGH -> FraudDecision.SUSPICIOUS;
            case CRITICAL -> FraudDecision.BLOCKED;
        };
    }

    /**
     * 결제 요청 처리 (위험도 분석 + 결정).
     */
    public FraudResult process(PaymentRequest request) {
        RiskLevel risk = assessRisk(request);
        FraudDecision decision = decide(risk);
        return new FraudResult(request, risk, decision);
    }

    /**
     * 처리 결과 래퍼.
     */
    public record FraudResult(PaymentRequest request, RiskLevel riskLevel, FraudDecision decision) {}
}

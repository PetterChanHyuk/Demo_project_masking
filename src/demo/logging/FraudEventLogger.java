package demo.logging;

import demo.model.*;
import demo.service.FraudDetectionService.FraudResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 부정거래 탐지 이벤트 로거.
 * 로그 메시지에 개인정보가 포함되지만, PIIConverter가 자동 마스킹 처리.
 */
public class FraudEventLogger {

    private static final Logger logger = LoggerFactory.getLogger(FraudEventLogger.class);

    /**
     * 결제 요청 수신 로그.
     */
    public void logPaymentReceived(PaymentRequest request) {
        Customer c = request.getCustomer();
        logger.info("[PAYMENT_RECEIVED] txId={} card={} amount={} merchant={} country={} " +
                    "customerId={} phone={} account={}",
                request.getTransactionId(),
                request.getCardNo(),
                request.getAmount(),
                request.getMerchantName(),
                request.getCountry(),
                c.getCustomerId(),
                c.getPhone(),
                c.getAccount());
    }

    /**
     * 위험도 분석 결과 로그.
     */
    public void logRiskAssessment(PaymentRequest request, RiskLevel riskLevel) {
        logger.info("[RISK_ASSESSMENT] txId={} riskLevel={} card={} amount={} overseas={}",
                request.getTransactionId(),
                riskLevel,
                request.getCardNo(),
                request.getAmount(),
                request.isOverseas());
    }

    /**
     * 최종 결정 로그.
     */
    public void logDecision(FraudResult result) {
        PaymentRequest req = result.request();
        Customer c = req.getCustomer();

        switch (result.decision()) {
            case APPROVED -> logger.info(
                    "[APPROVED] txId={} card={} amount={} merchant={} customerId={} phone={}",
                    req.getTransactionId(), req.getCardNo(), req.getAmount(),
                    req.getMerchantName(), c.getCustomerId(), c.getPhone());

            case SUSPICIOUS -> logger.warn(
                    "[SUSPICIOUS] txId={} card={} amount={} merchant={} country={} " +
                    "customerId={} phone={} residentNo={} - 모니터링 대상으로 등록됨",
                    req.getTransactionId(), req.getCardNo(), req.getAmount(),
                    req.getMerchantName(), req.getCountry(),
                    c.getCustomerId(), c.getPhone(), c.getResidentNo());

            case BLOCKED -> logger.error(
                    "[BLOCKED] txId={} card={} amount={} merchant={} country={} " +
                    "customerId={} phone={} residentNo={} account={} - 부정거래 차단됨! 고객 연락 필요",
                    req.getTransactionId(), req.getCardNo(), req.getAmount(),
                    req.getMerchantName(), req.getCountry(),
                    c.getCustomerId(), c.getPhone(), c.getResidentNo(), c.getAccount());
        }
    }

    /**
     * 전체 처리 흐름 로깅.
     */
    public void logFullProcess(FraudResult result) {
        logPaymentReceived(result.request());
        logRiskAssessment(result.request(), result.riskLevel());
        logDecision(result);
        logger.info("────────────────────────────────────────");
    }
}

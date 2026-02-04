package demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * PIIConverter(REDACT 모드) 동작 확인: 로그에 금지 키(password, pwd, pin, otp 등)가
 * key로 들어오면 value가 &lt;REDACTED&gt;로 출력되는지 시연한다.
 */
public class ForbiddenKeywordDemo {

    private static final Logger logger = LoggerFactory.getLogger(ForbiddenKeywordDemo.class);

    public static void main(String[] args) {
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("    ForbiddenKeywordPolicy 시연 (REDACT 모드)");
        System.out.println("    logs/forbidden-keyword-demo.log 에서 <REDACTED> 치환 확인");
        System.out.println("═══════════════════════════════════════════════════════════════\n");

        logger.warn("login user=admin password=secret123 pin=9876");
        logger.warn("auth AuthCode=abc123 pwd=xyz OTP=123456");
        logger.warn("request userId=u1 cvv=999 verification_code=8888");

        System.out.println("※ 메시지에 금지 키(password=, pwd=, pin= 등)가 포함되면");
        System.out.println("  콘솔·fraud-detection.log에는 안 나가고, logs/forbidden-keyword-demo.log 에만 저장됩니다.");
        System.out.println("  (어느 로거에서 찍었든 메시지 내용 기준으로 분기합니다.)");
    }
}

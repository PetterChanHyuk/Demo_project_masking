package demo.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;
import dictionary.ForbiddenKeywordPolicy;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 로그 메시지에 금지 키(key=value / key: value)가 포함돼 있는지 검사하는 필터.
 * 모듈의 ForbiddenKeywordPolicy와 동일한 키 집합을 사용한다.
 * <ul>
 *   <li>{@code denyWhenDetected=true}: 금지 키가 있으면 DENY (메인/콘솔 출력 차단)</li>
 *   <li>{@code denyWhenDetected=false}: 금지 키가 있을 때만 ACCEPT (별도 파일용)</li>
 * </ul>
 */
public class ForbiddenKeywordMessageFilter extends Filter<ILoggingEvent> {

    private static final Pattern KV = Pattern.compile(
            "([a-z0-9_\\-가-힣]+)\\s*(=|:)\\s*([^\\s,\\)\\]\\}]+)", Pattern.CASE_INSENSITIVE);

    private static final ForbiddenKeywordPolicy FORBIDDEN = new ForbiddenKeywordPolicy(
            ForbiddenKeywordPolicy.defaultForbiddenKeys(),
            ForbiddenKeywordPolicy.Mode.REDACT);

    /** true: 금지 키 발견 시 DENY, false: 금지 키 발견 시 ACCEPT / 없으면 DENY */
    private boolean denyWhenDetected = true;

    public void setDenyWhenDetected(boolean denyWhenDetected) {
        this.denyWhenDetected = denyWhenDetected;
    }

    @Override
    public FilterReply decide(ILoggingEvent event) {
        if (event == null || event.getFormattedMessage() == null) {
            return denyWhenDetected ? FilterReply.NEUTRAL : FilterReply.DENY;
        }
        boolean detected = containsForbiddenKey(event.getFormattedMessage());
        if (denyWhenDetected) {
            return detected ? FilterReply.DENY : FilterReply.NEUTRAL;
        }
        return detected ? FilterReply.ACCEPT : FilterReply.DENY;
    }

    private static boolean containsForbiddenKey(String message) {
        Matcher m = KV.matcher(message);
        while (m.find()) {
            if (FORBIDDEN.isForbidden(m.group(1))) return true;
        }
        return false;
    }
}

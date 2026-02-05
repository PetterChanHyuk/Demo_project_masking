# 금융권 카드 부정사용 탐지 데모

## 프로젝트 개요

금융권에서 카드 부정사용(Fraud) 탐지 이벤트를 로깅하는 데모 프로젝트입니다.  
**핵심 기능**: 로그에 개인정보(카드번호, 전화번호, 주민번호, 계좌번호)가 포함되더라도 **자동으로 마스킹**되어 저장됩니다.  
log-masking-module의 동작을 확인하기 위한 데모 코드입니다.

---

## 실행 방법

### FraudDetectionDemo (부정거래 탐지 시나리오)

1. Eclipse에서 `demo.FraudDetectionDemo` 실행 (Run As > Java Application)

**콘솔 출력 예시**
```
═══════════════════════════════════════════════════════════════
    금융권 카드 부정사용(Fraud) 탐지 데모
═══════════════════════════════════════════════════════════════

16:25:00 [WARN ] - [SUSPICIOUS] txId=TX009 card=9012-34**-****-1234 phone=010-****-3456 residentNo=860420-1****** ...
16:25:00 [ERROR] - [BLOCKED] txId=TX010 card=0123-45**-****-2345 phone=010-****-4567 residentNo=940625-2****** account=200-***-***678 ...

    처리 결과 요약
    승인: 8건
    의심: 1건
    차단: 1건
```

카드번호, 전화번호, 주민번호, 계좌번호가 로그에서 `***`로 마스킹되어 출력됩니다. 원본 데이터는 평문이지만 로그에는 자동 마스킹이 적용됩니다.

### ForbiddenKeywordDemo (금지 키 시연)

- `demo.ForbiddenKeywordDemo` 실행 (Run As > Java Application)
- 콘솔에는 안내 문구만 출력되고, 실제 로그는 `logs/forbidden-keyword-demo.log`에만 저장됩니다.

---

## 주요 컴포넌트

### FraudDetectionDemo.java (시작점)

10명의 고객 데이터와 결제 시나리오를 구성하며, 개인정보는 평문으로 전달됩니다.

```java
// 10명의 고객 데이터 - 개인정보 평문 포함
Customer c10 = new Customer("C010", "조위험", 
    "010-0123-4567",      // 평문 전화번호
    "940625-2123456",     // 평문 주민번호
    "200-012-345678");    // 평문 계좌번호

// 결제 요청 - 카드번호 평문
new PaymentRequest("TX010", c10, 
    "0123-4567-8901-2345", // 평문 카드번호
    5_000_000, 
    "CryptoExchange", "CRYPTO", "RU", true)
```

### FraudDetectionService.java (위험도 판단)

위험도 점수에 따라 APPROVED / SUSPICIOUS / BLOCKED를 결정합니다.

```java
// 위험도 점수 계산
if (해외결제) riskScore += 2
if (고위험국가) riskScore += 3    // RU, CN, NG, VN
if (100만원이상) riskScore += 2
if (고위험가맹점) riskScore += 3  // CRYPTO, GAMBLING

// TX010: 러시아 + 암호화폐 + 500만원 = 11점 → CRITICAL → BLOCKED
```

### FraudEventLogger.java (로그 기록)

SLF4J Logger에 평문 개인정보가 전달되며, Logback의 PIIConverter를 통해 출력 시점에 마스킹됩니다.

```java
logger.error("[BLOCKED] txId={} card={} phone={} residentNo={} account={}",
    req.getTransactionId(),
    req.getCardNo(),         // 0123-4567-8901-2345
    c.getPhone(),            // 010-0123-4567
    c.getResidentNo(),       // 940625-2123456
    c.getAccount());         // 200-012-345678
```

### logback.xml (마스킹 설정)

`%msg` 출력 전에 PIIConverter를 거치도록 설정합니다.

```xml
<conversionRule conversionWord="msg" 
                converterClass="strategy.masking.PIIConverter" />
```

### PIIConverter (마스킹 엔진 연결)

로그 메시지를 마스킹 엔진에 넘기고, 마스킹된 결과를 반환합니다.

```java
public class PIIConverter extends ClassicConverter {
    private static final KeywordBasedLogMaskingEngine ENGINE = createEngine();

    @Override
    public String convert(ILoggingEvent event) {
        String message = event.getFormattedMessage();
        return ENGINE.mask(message);
    }
}
```

### KeywordBasedLogMaskingEngine (마스킹 로직)

로그에서 `key=value` 형태를 파싱하고, 키에 따라 금지 키 처리 또는 PII 마스킹을 적용합니다.

```java
// 1. 정규식으로 key=value 파싱
"card=0123-4567-8901-2345" 
    → key: "card", value: "0123-4567-8901-2345"

// 2. 키워드 사전에서 타입 확인
dict.resolve("card") → PiiType.CARD

// 3. 해당 마스커 적용
PrimaryAccountNumber.convert("0123-4567-8901-2345")
    → "0123-45**-****-2345"
```

---

## 로그 파일

| 경로 | 설명 |
|------|------|
| `logs/fraud-detection.log` | 메인 로그. 금지 키 포함 메시지는 제외됨. INFO 이상 저장. WARN/ERROR는 콘솔에도 출력. |
| `logs/forbidden-keyword-demo.log` | 금지 키가 포함된 메시지만 저장. |

**fraud-detection.log 출력 예시**
```
2026-02-04 16:25:00.123 [INFO ] - [PAYMENT_RECEIVED] txId=TX001 card=1234-56**-****-3456 ...
2026-02-04 16:25:00.125 [INFO ] - [APPROVED] txId=TX001 ...
...
2026-02-04 16:25:00.150 [ERROR] - [BLOCKED] txId=TX010 card=0123-45**-****-2345 ...
```

---

## 금지 키(ForbiddenKeyword) 데모 & 로그 분리

모듈은 **금지 키**(password, pwd, pin, otp, cvv, authcode 등)가 `key=` 형태로 로그에 들어오면 value를 `<REDACTED>`로 치환합니다. 이 동작 시연과, 실수로 금지 키를 넣은 로그를 메인 로그와 분리하기 위한 코드가 포함되어 있습니다.

### ForbiddenKeywordDemo (실행 파일)

- **실행**: `demo.ForbiddenKeywordDemo` (Run As > Java Application)
- **역할**: 로그에 금지 키를 포함한 메시지를 남겨, PIIConverter(REDACT 모드)가 value를 `<REDACTED>`로 바꾸는지 확인하는 시연용
- **출력**: 콘솔에는 안내 문구만 나오고, 실제 로그는 `logs/forbidden-keyword-demo.log`에만 저장됨

### ForbiddenKeywordMessageFilter (내용 기준 필터)

- **위치**: `demo.logging.ForbiddenKeywordMessageFilter`
- **역할**: 로그 **메시지 내용**에 금지 키가 `key=value` 형태로 포함돼 있는지 검사 (모듈의 `ForbiddenKeywordPolicy.defaultForbiddenKeys()`와 동일한 키 사용)
- **옵션**
  - `denyWhenDetected=true`: 금지 키가 있으면 해당 앱ender에서는 **출력 안 함** (콘솔·fraud-detection.log용)
  - `denyWhenDetected=false`: 금지 키가 **있을 때만** 해당 앱ender로 **출력** (forbidden-keyword-demo.log용)

어느 Logger를 쓰든 메시지에 금지 키가 들어가면 그 로그만 별도 파일로만 저장되고, 메인/콘솔에는 나오지 않습니다.

### logback.xml (앱ender별 필터)

| 앱ender | 필터 | 동작 |
|--------|------|------|
| STDOUT | `ForbiddenKeywordMessageFilter` (denyWhenDetected=true) | 금지 키 포함 시 콘솔 미출력 |
| FILE (fraud-detection.log) | 동일 | 금지 키 포함 시 이 파일에 미기록 |
| FILE_FORMAT_DEMO (forbidden-keyword-demo.log) | 동일 (denyWhenDetected=false) | 금지 키 포함 시 **이 파일에만** 기록 |

---

## 컴포넌트 요약

| 순서 | 컴포넌트 | 역할 |
|------|----------|------|
| 1 | FraudDetectionDemo | 10명 고객 데이터 + 결제 시뮬레이션 |
| 2 | FraudDetectionService | 위험도 분석 (해외/고액/고위험 가맹점) |
| 3 | FraudEventLogger | SLF4J로 로그 기록 (평문) |
| 4 | logback.xml | PIIConverter 연결 설정 + 금지 키 필터 |
| 5 | PIIConverter | Logback → 마스킹 엔진 연결 |
| 6 | KeywordBasedLogMaskingEngine | key=value 파싱 + PII·금지 키 자동 처리 |
| 7 | 각 마스커 | 카드/전화/주민/계좌 마스킹 규칙 적용 |
| (추가) | ForbiddenKeywordDemo | 금지 키 REDACT 시연용 실행 파일 |
| (추가) | ForbiddenKeywordMessageFilter | 메시지 내용 기준: 금지 키 포함 시 별도 파일로만 저장 |

---

## 마스킹 규칙

| PII 유형 | 입력 예시 | 출력 예시 |
|----------|-----------|-----------|
| 카드번호 | `1234-5678-9012-3456` | `1234-56**-****-3456` |
| 전화번호 | `010-1234-5678` | `010-****-5678` |
| 주민번호 | `850101-1234567` | `850101-1******` |
| 계좌번호 | `110-123-456789` | `110-***-***789` |

---

## 프로젝트 구조

```
Demo_project_masking/
├── src/demo/
│   ├── FraudDetectionDemo.java         ← 메인 (10명 테스트 데이터)
│   ├── ForbiddenKeywordDemo.java       ← 금지 키 REDACT 시연용
│   ├── model/
│   │   ├── Customer.java               ← 고객 정보
│   │   ├── PaymentRequest.java         ← 결제 요청
│   │   ├── RiskLevel.java              ← 위험도 Enum
│   │   └── FraudDecision.java          ← 결정 Enum
│   ├── service/
│   │   └── FraudDetectionService.java  ← 위험도 판단
│   └── logging/
│       ├── FraudEventLogger.java       ← 이벤트 로깅
│       └── ForbiddenKeywordMessageFilter.java  ← 금지 키 포함 시 별도 파일로만 저장 (내용 기준)
├── resources/
│   └── logback.xml                     ← 로깅 설정 (금지 키 필터 포함)
└── logs/
    ├── fraud-detection.log             ← 메인 로그 (금지 키 포함 메시지 제외)
    └── forbidden-keyword-demo.log      ← 금지 키 포함 메시지만 저장
```

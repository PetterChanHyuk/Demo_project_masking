# 🎤 금융권 카드 부정사용 탐지 데모 - 발표 가이드

## 프로젝트 개요

금융권에서 카드 부정사용(Fraud) 탐지 이벤트를 로깅하는 시스템입니다.  
**핵심 기능**: 로그에 개인정보(카드번호, 전화번호, 주민번호, 계좌번호)가 포함되더라도 **자동으로 마스킹**되어 저장됩니다.

---

## 1. 데모 실행 & 결과 보여주기

### 실행 방법
1. Eclipse에서 `demo.FraudDetectionDemo` 실행 (Run As > Java Application)

### 콘솔 출력 결과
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

**설명 포인트**: 
> "보시면 카드번호, 전화번호, 주민번호, 계좌번호가 모두 `***`로 마스킹되어 있습니다. 원본 데이터에는 평문으로 있지만, 로그에는 자동으로 마스킹됩니다."

---

## 2. 코드 따라가며 설명

### 📁 FraudDetectionDemo.java (시작점)
```java
// 10명의 고객 데이터 - 개인정보 평문 포함
Customer c10 = new Customer("C010", "조위험", 
    "010-0123-4567",      // ← 평문 전화번호
    "940625-2123456",     // ← 평문 주민번호
    "200-012-345678");    // ← 평문 계좌번호

// 결제 요청 - 카드번호 평문
new PaymentRequest("TX010", c10, 
    "0123-4567-8901-2345", // ← 평문 카드번호
    5_000_000, 
    "CryptoExchange", "CRYPTO", "RU", true)
```

> "여기 보시면 고객 데이터에 실제 개인정보가 들어있습니다."

---

### 📁 FraudDetectionService.java (위험도 판단)
```java
// 위험도 점수 계산
if (해외결제) riskScore += 2
if (고위험국가) riskScore += 3    // RU, CN, NG, VN
if (100만원이상) riskScore += 2
if (고위험가맹점) riskScore += 3  // CRYPTO, GAMBLING

// TX010: 러시아 + 암호화폐 + 500만원 = 11점 → CRITICAL → BLOCKED
```

> "TX010 거래는 러시아에서 암호화폐 거래소로 500만원 결제 시도입니다. 총 11점으로 CRITICAL 등급, 즉 부정거래로 차단됩니다."

---

### 📁 FraudEventLogger.java (로그 기록)
```java
// ⚠️ 여기서 개인정보가 평문으로 로그에 전달됨!
logger.error("[BLOCKED] txId={} card={} phone={} residentNo={} account={}",
    req.getTransactionId(),
    req.getCardNo(),         // 0123-4567-8901-2345
    c.getPhone(),            // 010-0123-4567
    c.getResidentNo(),       // 940625-2123456
    c.getAccount());         // 200-012-345678
```

> "여기가 핵심입니다. SLF4J Logger에 **평문 개인정보**가 그대로 전달됩니다. 하지만 걱정하지 마세요, 다음 단계에서 마스킹이 일어납니다."

---

### 📁 logback.xml (마스킹 설정)
```xml
<!-- 이 한 줄이 마법! -->
<conversionRule conversionWord="msg" 
                converterClass="strategy.masking.PIIConverter" />
```

> "logback 설정에서 `%msg`(로그 메시지) 출력 전에 `PIIConverter`를 거치도록 설정했습니다."

---

### 📁 PIIConverter.java (마스킹 엔진 연결)
```java
public class PIIConverter extends ClassicConverter {
    private static final KeywordBasedLogMaskingEngine ENGINE = createEngine();

    @Override
    public String convert(ILoggingEvent event) {
        String message = event.getFormattedMessage();  // 평문 메시지
        return ENGINE.mask(message);                    // 마스킹 후 반환!
    }
}
```

> "로그 메시지가 출력되기 전에 여기를 거칩니다. 평문 메시지를 받아서 마스킹 엔진에 넘기고, 마스킹된 결과를 반환합니다."

---

### 📁 KeywordBasedLogMaskingEngine.java (마스킹 로직)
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

> "엔진은 로그에서 `card=`, `phone=`, `residentNo=` 같은 키워드를 찾아서 해당 값을 자동으로 마스킹합니다."

---

## 3. 로그 파일 확인

**경로**: `logs/fraud-detection.log`

```
2026-02-04 16:25:00.123 [INFO ] - [PAYMENT_RECEIVED] txId=TX001 card=1234-56**-****-3456 ...
2026-02-04 16:25:00.125 [INFO ] - [APPROVED] txId=TX001 ...
...
2026-02-04 16:25:00.150 [ERROR] - [BLOCKED] txId=TX010 card=0123-45**-****-2345 ...
```

> "파일에도 마스킹된 상태로 저장됩니다. INFO 레벨은 파일에만, WARN/ERROR는 콘솔에도 출력됩니다."

---

## 4. 금지 키(ForbiddenKeyword) 데모 & 로그 분리

모듈은 **금지 키**(password, pwd, pin, otp, cvv, authcode 등)가 `key=` 형태로 로그에 들어오면 value를 `<REDACTED>`로 치환합니다. 이 동작 시연과, 실수로 금지 키를 넣은 로그를 메인 로그와 분리하기 위한 코드가 추가되어 있습니다.

### 4.1 ForbiddenKeywordDemo (실행 파일)

- **실행**: `demo.ForbiddenKeywordDemo` (Run As > Java Application)
- **역할**: 로그에 금지 키를 포함한 메시지를 남겨, PIIConverter(REDACT 모드)가 value를 `<REDACTED>`로 바꾸는지 확인하는 시연용
- **출력**: 콘솔에는 안내 문구만 나오고, 실제 로그는 `logs/forbidden-keyword-demo.log`에만 저장됨

### 4.2 ForbiddenKeywordMessageFilter (내용 기준 필터)

- **위치**: `demo.logging.ForbiddenKeywordMessageFilter`
- **역할**: 로그 **메시지 내용**에 금지 키가 `key=value` 형태로 포함돼 있는지 검사 (모듈의 `ForbiddenKeywordPolicy.defaultForbiddenKeys()`와 동일한 키 사용)
- **옵션**
  - `denyWhenDetected=true`: 금지 키가 있으면 해당 앱ender에서는 **출력 안 함** (콘솔·fraud-detection.log용)
  - `denyWhenDetected=false`: 금지 키가 **있을 때만** 해당 앱ender로 **출력** (forbidden-keyword-demo.log용)

**어느 Logger를 쓰든** 메시지에 금지 키가 들어가면 그 로그만 별도 파일로만 가고, 메인/콘솔에는 나오지 않습니다.

### 4.3 logback.xml (앱ender별 필터)

| 앱ender | 필터 | 동작 |
|--------|------|------|
| STDOUT | `ForbiddenKeywordMessageFilter` (denyWhenDetected=true) | 금지 키 포함 시 콘솔 미출력 |
| FILE (fraud-detection.log) | 동일 | 금지 키 포함 시 이 파일에 미기록 |
| FILE_FORMAT_DEMO (forbidden-keyword-demo.log) | 동일 (denyWhenDetected=false) | 금지 키 포함 시 **이 파일에만** 기록 |

---

## 📌 핵심 포인트 요약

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
│   ├── ForbiddenKeywordDemo.java      ← 금지 키 REDACT 시연용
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

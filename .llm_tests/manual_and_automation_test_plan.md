# Test Plan: Migrated Java Spring Boot Attendance Project

---

## 1. Unit Test Inventory

### 1.1 `ProjectApplication`

| Class/Method | What to Assert |
|---|---|
| `main()` | Application context loads without errors; `@EnableScheduling` bean is registered; `@SpringBootApplication` triggers component scan |
| Spring Context | All beans (`AttendanceController`, `AttendanceCronPM`, services, `SoapClient`) are present in context |

```java
@SpringBootTest
class ProjectApplicationTest {
    @Autowired ApplicationContext ctx;

    @Test void contextLoads() { assertNotNull(ctx); }

    @Test void schedulingEnabled() {
        assertNotNull(ctx.getBean(AttendanceCronPM.class));
    }
}
```

---

### 1.2 `AttendanceController`

| Method | Inputs | Assert |
|---|---|---|
| `buildSummary(int, String)` | `(1, "Manual")` | Returns `"1 Employee (Manual)"` |
| `buildSummary(int, String)` | `(5, "Manual")` | Returns `"5 Employees (Manual)"` |
| `buildSummary(int, String)` | `(0, "Auto")` | Returns `"0 Employees"` (non-manual path) |
| `buildSummary(int, String)` | `(1, "MANUAL")` | Case-insensitive match; returns `"1 Employee (Manual)"` |
| `sendAttendanceEmailHtml()` | Valid date range | Returns `200 OK` with summary body |
| `sendAttendanceEmailHtml()` | Null params (Cron call) | Defaults to today's date; no NPE thrown |
| `sendAttendanceEmailHtml()` | SOAP failure | Returns `500` or appropriate error response |

```java
@ExtendWith(MockitoExtension.class)
class AttendanceControllerTest {

    @InjectMocks AttendanceController controller;
    @Mock AttendanceService attendanceService;
    @Mock SoapClient soapClient;
    @Mock EmailService emailService;
    @Mock WeeklyAttendanceReportService weeklyReportService;
    @Mock AttendanceReportLogService reportLogService;

    @Test void buildSummary_singular_manual() {
        String result = invokePrivate("buildSummary", 1, "Manual");
        assertEquals("1 Employee (Manual)", result);
    }

    @Test void buildSummary_plural_manual() {
        String result = invokePrivate("buildSummary", 3, "Manual");
        assertEquals("3 Employees (Manual)", result);
    }

    @Test void buildSummary_caseInsensitive() {
        String result = invokePrivate("buildSummary", 1, "MANUAL");
        assertEquals("1 Employee (Manual)", result);
    }
}
```

---

### 1.3 `AttendanceCronPM`

| Method | Inputs | Assert |
|---|---|---|
| `sendDailyEmail()` | Normal execution | `attendanceController.sendAttendanceEmailHtml(null, null, null, "Cron")` called exactly once |
| `sendDailyEmail()` | Controller throws `RuntimeException` | Exception is caught; no re-throw; error is logged |
| `sendDailyEmail()` | Controller throws `NullPointerException` | Same catch behavior (broad `Exception` catch) |
| Cron expression | `"0 0 21 * * *"` | Parses as valid cron; fires at 21:00 daily |

```java
@ExtendWith(MockitoExtension.class)
class AttendanceCronPMTest {

    @Mock WeeklyAttendanceReportService weeklyReportService;
    @Mock AttendanceController attendanceController;
    @InjectMocks AttendanceCronPM cron;

    @Test void sendDailyEmail_callsController() throws Exception {
        cron.sendDailyEmail();
        verify(attendanceController, times(1))
            .sendAttendanceEmailHtml(null, null, null, "Cron");
    }

    @Test void sendDailyEmail_swallowsException() throws Exception {
        doThrow(new RuntimeException("SOAP down"))
            .when(attendanceController)
            .sendAttendanceEmailHtml(any(), any(), any(), eq("Cron"));
        assertDoesNotThrow(() -> cron.sendDailyEmail());
    }
}
```

---

### 1.4 Supporting Services (Stubs — expand when source is available)

| Class | Key Assertions |
|---|---|
| `AttendanceService` | Returns correct `AttendanceRecord` list for date range; empty list for no-data dates |
| `EmailService` | MIME message constructed with correct recipients, subject, HTML body |
| `WeeklyAttendanceReportService` | Weekly aggregation logic; correct date boundary (Mon–Sun) |
| `AttendanceReportLogService` | Log entry persisted with correct timestamp and status |
| `SoapClient` | Sends well-formed SOAP envelope; handles `SOAPException` gracefully |
| `SoapParser` | Parses valid `SOAPMessage` into `AttendanceSoapData`; throws on malformed XML |

---

## 2. Automated Test Plan

### 2.1 Integration Tests

#### Application Context Integration

```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class ApplicationIntegrationTest {
    @Test void contextLoads() { /* passes if no startup exception */ }
    @Test void schedulerBeansRegistered() { /* verify cron beans exist */ }
}
```

#### REST API Integration — `AttendanceController`

| Test ID | Endpoint | Method | Input | Expected Response |
|---|---|---|---|---|
| `API-01` | `/api/attendance` | `GET` | Valid date range params | `200
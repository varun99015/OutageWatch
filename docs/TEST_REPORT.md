# Test Report

**Execution Command:** `mvn clean test`  
**Java Version:** 21.0.11  
**Build Tool:** Apache Maven 3.9.16  
**Status:** **BUILD SUCCESS**  
**Total Tests:** 38  
**Failures:** 0  
**Errors:** 0  
**Skipped:** 0  

---

## 1. Summary by Module

| Module | Test Classes | Tests Run | Failures | Errors | Skipped | Status |
|---|---|---|---|---|---|---|
| **api-gateway** | 1 | 7 | 0 | 0 | 0 | PASSED |
| **subscriber-service** | 5 | 17 | 0 | 0 | 0 | PASSED |
| **report-service** | 2 | 7 | 0 | 0 | 0 | PASSED |
| **insights-service** | 2 | 7 | 0 | 0 | 0 | PASSED |
| **Total** | **10** | **38** | **0** | **0** | **0** | **100% PASS** |

---

## 2. Test Details by Class

### `api-gateway`
- **`JwtAuthenticationFilterTest` (7 tests):**
  - `publicEndpoints_ShouldBypassAuthentication`: Verifies `/auth/login` proceeds without Authorization header.
  - `publicEndpointRegister_ShouldBypassAuthentication`: Verifies `/auth/register` proceeds without token.
  - `protectedEndpoint_MissingToken_ShouldReturn401`: Verifies 401 when header is omitted.
  - `protectedEndpoint_InvalidToken_ShouldReturn401`: Verifies 401 on malformed or invalid signature.
  - `protectedEndpoint_ExpiredToken_ShouldReturn401`: Verifies 401 when token expiration is in the past.
  - `protectedEndpoint_ValidToken_ShouldPassAndForwardHeaders`: Verifies token validation and mutation of `X-User-Id` and `X-User-Area` headers.
  - `corsPreflightOptions_ShouldBypassAuthentication`: Verifies CORS `OPTIONS` preflight requests bypass JWT blocking.

### `subscriber-service`
- **`JwtServiceTest` (3 tests):**
  - `shouldGenerateAndValidateValidToken`: Validates JJWT generation and claims extraction (`sub`, `email`, `area`).
  - `shouldRejectInvalidToken`: Validates return of `false` on tampered tokens.
  - `shouldRejectExpiredToken`: Validates return of `false` on expired timestamps.
- **`AuthServiceTest` (7 tests):**
  - `register_Success`: User creation and password hashing.
  - `register_DuplicateEmailThrowsException`: Rejection of duplicate email with 400.
  - `login_Success`: Successful login returning JWT and user ID.
  - `login_InvalidPasswordThrowsBadCredentials`: 401 on bad password.
  - `login_UnknownEmailThrowsBadCredentials`: 401 on unknown email.
  - `getUser_Found`: Retrieval of subscriber details by UUID.
  - `getUser_NotFoundThrowsException`: 404 on nonexistent user.
- **`AuthControllerTest` (4 tests - MockMvc):**
  - `register_ReturnsCreated`: 201 Created on valid registration.
  - `register_InvalidEmail_ReturnsBadRequest`: 400 on invalid email format.
  - `login_Success`: 200 OK with AuthResponse JSON.
  - `login_BadCredentials_ReturnsUnauthorized`: 401 Unauthorized on failed auth.
- **`SubscriberControllerTest` (2 tests - MockMvc):**
  - `getSubscriber_Found`: 200 OK with subscriber JSON.
  - `getSubscriber_NotFound_Returns404`: 404 Not Found on missing ID.
- **`SubscriberIntegrationTest` (1 test - SpringBootTest with H2):**
  - `fullSubscriberFlow_RegisterLoginAndFetch`: End-to-end integration test validating Registration -> Login -> Get Subscriber.

### `report-service`
- **`ReportServiceTest` (4 tests):**
  - `createReport_WhenSubscriberServiceUp_SetsVerifiedTrueAndUsesSubscriberArea`: Verifies Feign call to subscriber-service sets `verified=true`, resolves user's registered area, saves report, and publishes `ReportSubmittedEvent`.
  - `createReport_WhenSubscriberServiceDown_FallbackSetsVerifiedFalseAndUsesRequestArea`: Proves that when subscriber-service fails or times out, Resilience4j fallback marks `verified=false`, preserves request area, saves report, and publishes event.
  - `getAllReports_ReturnsList`: Verifies listing reports.
  - `getReportById_Found`: Verifies report lookup by ID.
- **`ReportControllerTest` (3 tests - MockMvc):**
  - `submitReport_ValidPayload_ReturnsCreated`: 201 Created on valid report submission.
  - `submitReport_MissingArea_ReturnsBadRequest`: 400 on empty area.
  - `listReports_ReturnsOk`: 200 OK with report array.

### `insights-service`
- **`OutageThresholdLogicTest` (5 tests):**
  - `fourReports_ShouldNotConfirmOutage`: Verifies 4 reports do not reach threshold N=5 (outage remains unconfirmed).
  - `fiveReports_ShouldConfirmOutageAndPublishEvent`: Verifies 5 distinct reports confirm outage, set status to `ACTIVE`, publish `OutageConfirmedEvent`, and trigger mock notification log.
  - `duplicateUserInSameWindow_ShouldBeIgnored`: Idempotency check: duplicate report from same reporter within rolling window is ignored.
  - `unverifiedReport_RecordedButDoesNotCountTowardsThreshold`: Verifies `verified=false` report is stored in logs but not counted towards threshold.
  - `autoResolve_ResolvesOutagesOlderThanThirtyMinutes`: Verifies scheduler resolves outages inactive for >30 minutes.
- **`OutageControllerTest` (2 tests - MockMvc):**
  - `getActiveOutages_ReturnsList`: 200 OK with active outages.
  - `getActiveOutages_WithAreaFilter_ReturnsFilteredList`: 200 OK with filtered active outages.

---

## 3. Maven Reactor Build Output Excerpt

```text
[INFO] ------------------------------------------------------------------------
[INFO] Reactor Summary for OutageWatch 0.0.1-SNAPSHOT:
[INFO] 
[INFO] OutageWatch ........................................ SUCCESS [  1.691 s]
[INFO] api-gateway ........................................ SUCCESS [ 25.484 s]
[INFO] subscriber-service ................................. SUCCESS [ 48.867 s]
[INFO] report-service ..................................... SUCCESS [ 34.853 s]
[INFO] insights-service ................................... SUCCESS [ 22.642 s]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  02:14 min
[INFO] Finished at: 2026-11-21T16:24:50+05:30
[INFO] ------------------------------------------------------------------------
```

## 4. Local Dashboard Verification — 2026-11-30

The full Maven verification completed successfully after the dashboard changes:

```text
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Dashboard backend tests (`python -B -m unittest dashboard.test_server`) passed
3/3 tests. Browser validation confirmed the dashboard renders its service map
and controls. Docker Compose status and real start/stop behavior could not be
validated because the Docker Desktop daemon was unavailable.

package org.softspace.customer.integration;

import com.github.tomakehurst.wiremock.http.Fault;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.softspace.customer.dto.customer.request.CreateCustomerRequest;
import org.softspace.customer.dto.error.ErrorResponse;
import org.softspace.customer.exception.error.ErrorCode;
import org.softspace.customer.request.dto.RequestBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.jdbc.Sql;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CustomerClientTest extends IntegrationTestBase {

    // ======= User Profile Client Tests ===========

    @BeforeEach
    void resetWireMock() {
        userProfileWireMock.resetAll();
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("User profile no valid date response. Negative test")
    @Test
    void userProfileClientValidationExceptionTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();
        UUID responsibleManagerGuid = createCustomerRequest.responsibleManagerGuid();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader(
                                                "Content-Type",
                                                "application/json"
                                        )
                                        .withBody("""
                                                {
                                                  "guids": [
                                                    "%s"
                                                  ]
                                                }
                                                """
                                                .formatted(responsibleManagerGuid))
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        assertNotNull(body);
        assertEquals(ErrorCode.VALIDATION_ERROR.name(), body.status());
        assertNotNull(body.details());
        assertTrue(body.details().containsKey("userProfileGuid"));

        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("Check empty user profile response. Negative test")
    @Test
    void emptyUserProfileClientTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader(
                                                "Content-Type",
                                                "application/json"
                                        )
                                        .withBodyFile("empty-user-profile-response.json")
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        assertNotNull(body);
        assertEquals(ErrorCode.VALIDATION_ERROR.name(), body.status());
        assertNotNull(body.details());
        assertTrue(body.details().containsKey("userProfileGuid"));
        assertTrue(body.details().containsKey("responsibleManagerGuid"));


        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("Check invalid json of user profile response. Negative test")
    @Test
    void userProfileClientWithInvalidJsonTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withStatus(200)
                                        .withHeader(
                                                "Content-Type",
                                                "application/json"
                                        )
                                        .withBody("""
                                                {" invalid: json
                                                """)
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertNotNull(body);
        assertEquals(ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE.name(), body.status());


        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }


    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("Client service error exception. Negative test")
    @Test
    void userProfileClientUnavailableExceptionTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withStatus(500)
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertNotNull(body);
        assertEquals(ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE.name(), body.status());


        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("User profile client InternalException. Negative test")
    @Test
    void userProfileClientInternalExceptionTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withStatus(400)
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertNotNull(body);
        assertEquals(ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE.name(), body.status());

        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("User profile client time over exception. Negative test")
    @Test
    void userProfileClientTimeoutExceptionTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withFixedDelay(5000)
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertNotNull(body);
        assertEquals(ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE.name(), body.status());

        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                1,
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }

    @Sql(
            scripts = "classpath:sql/customer/truncate.sql",
            executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD
    )
    @Sql(
            scripts = "classpath:sql/customer/cleanup.sql",
            executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD
    )
    @DisplayName("User profile client connection exception. Negative test")
    @Test
    void userProfileClientConnectionExceptionTest() {
        // Given
        CreateCustomerRequest createCustomerRequest = RequestBuilder.getCreateCustomerRequest();

        // Create mock request
        userProfileWireMock.stubFor(
                get(urlPathEqualTo("/api/v1/users/exist"))
                        .withQueryParam("guids", matching(".+"))
                        .willReturn(
                                aResponse()
                                        .withFault(Fault.CONNECTION_RESET_BY_PEER)
                        )
        );

        // Execute and then
        ResponseEntity<ErrorResponse> customerResponse = testRestTemplate.postForEntity(BASE_URL, createCustomerRequest, ErrorResponse.class);
        ErrorResponse body = customerResponse.getBody();
        HttpHeaders headers = customerResponse.getHeaders();

        assertEquals(MediaType.APPLICATION_JSON, headers.getContentType());
        assertThat(customerResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);

        assertNotNull(body);
        assertEquals(ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE.name(), body.status());

        Integer countNewCustomers = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customer",
                Integer.class
        );
        assertEquals(0, countNewCustomers);
        userProfileWireMock.verify(
                getRequestedFor(
                        urlPathEqualTo("/api/v1/users/exist")
                )
        );
    }
}

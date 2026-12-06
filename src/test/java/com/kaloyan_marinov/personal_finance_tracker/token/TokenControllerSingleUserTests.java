package com.kaloyan_marinov.personal_finance_tracker.token;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

import org.junit.jupiter.api.Assertions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;

import com.kaloyan_marinov.personal_finance_tracker.Utilities;
import com.kaloyan_marinov.personal_finance_tracker.user.UserRequestCreate;
import com.kaloyan_marinov.personal_finance_tracker.user.UserResponseCreate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(
    properties = {
        "spring.datasource.url=jdbc:h2:mem:test",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.mysql.sql",
        "pft.security.secret.key=secret-value-that-must-be-of-at-least-256-bits-aka-32-bytes"
    }
)
@AutoConfigureRestTestClient
/*
The following annotation is required,
because it creates a `MockMvc` bean that has the security filter chain,
and then the `RestTestClient` binds to the created `MockMvc` bean.
*/
@AutoConfigureMockMvc
@Transactional
class TokenControllerSingleUserTests {

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Test
    void create_01() {
        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/tokens")
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            .expectHeader().doesNotExist("Set-Cookie")
        ;
    }

    /*
    The last assertion within `create_1` cannot detect a session,
    because `MockMvc` has no «servlet container» to write `Set-Cookie: JSESSIONID=...`.

    So this test inspects the server-side request instead.
    */
    @Test
    void create_02() throws Exception {
        // Act.
        MvcResult mvcResult = mockMvc
            .perform(
                MockMvcRequestBuilders.post("/api/v1/tokens")
            )
            .andReturn()
        ;

        // Assert.
        Assertions.assertEquals(
            HttpStatus.UNAUTHORIZED.value(),
            mvcResult.getResponse().getStatus()
        );
        Assertions.assertNull(
            mvcResult.getRequest().getSession(false)
        );
    }

    @Test
    void create_03() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        String wrongUsername = "wrong-" + userRequestCreate.email();
        String wrongPassword = "wrong-" + userRequestCreate.password();

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/tokens")
            .headers(
                h -> h.setBasicAuth(
                    wrongUsername,
                    wrongPassword
                )
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
        ;
    }

    @Test
    void create_04() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        String wrongPassword = "wrong-" + userRequestCreate.password();

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/tokens")
            .headers(
                h -> h.setBasicAuth(
                    userRequestCreate.email(),
                    wrongPassword
                )
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
        ;
    }

    @Test
    void create_05() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/tokens")
            .headers(
                h -> h.setBasicAuth(
                    userRequestCreate.email(),
                    userRequestCreate.password()
                )
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.OK)
            .expectBody()
            .jsonPath("$.length()").isEqualTo(1)
            .jsonPath("$.accessToken").value(
                v -> Assertions.assertInstanceOf(
                    String.class,
                    v
                )
            )
        ;
    }

    @Test
    void create_06() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        // Act.
        // (
        // At first sight,
        // it might seem faulty
        // for the encompassing test case
        // to invoke the `Utilities.obtainAccessToken` method.
        //
        // However,
        // the purpose of the encompassing test case is not solely to obtain a token;
        // its purpose is to make assertions about the structure of the obtained token.
        // )
        Instant instantBefore = Instant.now().truncatedTo(ChronoUnit.SECONDS);

        String accessToken = Utilities.obtainAccessToken(
            restTestClient,
            userRequestCreate.email(),
            userRequestCreate.password()
        );

        Instant instantAfter = Instant.now();

        // Assert.
        Jwt jwt = jwtDecoder.decode(accessToken);

        Assertions.assertEquals(
            "HS256",
            jwt.getHeaders().get("alg")
        );
        Assertions.assertEquals(
            userResponseCreate.id(),
            (
                (Number) jwt.getClaim("userId")
            ).longValue()
        );
        Assertions.assertEquals(
            userResponseCreate.username(),
            jwt.getSubject()
        );

        Instant instantOfExpiration = jwt.getExpiresAt();

        Assertions.assertFalse(
            instantOfExpiration.isBefore(
                instantBefore.plus(Duration.ofHours(1))
            )
        );
        Assertions.assertFalse(
            instantOfExpiration.isAfter(
                instantAfter.plus(Duration.ofHours(1))
            )
        );
    }

    /*
    The payload of a JWT is only `base64`-encoded (not encrypted),
    so it must not contain the password of the application user.
    */
    @Test
    void create_07() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        // Act.
        // (
        // At first sight,
        // it might seem faulty
        // for the encompassing test case
        // to invoke the `Utilities.obtainAccessToken` method.
        //
        // However,
        // the purpose of the encompassing test case is not solely to obtain a token;
        // its purpose is to make assertions about the payload of the obtained token.
        // )
        String accessToken = Utilities.obtainAccessToken(
            restTestClient,
            userRequestCreate.email(),
            userRequestCreate.password()
        );

        // Assert.
        String encodedPayload = accessToken.split("\\.")[1];
        String payload = new String(
            Base64.getUrlDecoder().decode(encodedPayload),
            StandardCharsets.UTF_8
        );

        Assertions.assertTrue(
            payload.contains(
                userRequestCreate.username()
            )
        );
        Assertions.assertTrue(
            payload.contains(
                userResponseCreate.id().toString()
            )
        );
        Assertions.assertFalse(
            payload.contains(
                userRequestCreate.email()
            )
        );
        Assertions.assertFalse(
            payload.contains(
                userRequestCreate.password()
            )
        );
    }

    /*
    `GET /api/v1/tokens` with no credentials
    should result in a 401 HTTP response with `WWW-Authenticate` starting with `Bearer`.
    */
    @Test
    void create_08_with_wrong_http_verb() {
        // Arrange.

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .get().uri("/api/v1/tokens")
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            // Make an assertion about the scheme, but not about the parameters that follow it.
            // (This assertion is focused on which `SecurityFilterChain` handles the request.)
            .expectHeader().valueMatches(
                "WWW-Authenticate",
                "Bearer( .*)?"
            )
            // Make an assertion about both the scheme, and the parameters that follow it.
            .expectHeader().valueEquals(
                "WWW-Authenticate",
                "Bearer resource_metadata=\"http://localhost/.well-known/oauth-protected-resource\""
            )
        ;
    }

    /*
    `GET /api/v1/tokens` with valid Basic credentials
    should result in a 401 HTTP response with `WWW-Authenticate` starting with `Bearer`.
    */
    @Test
    void create_09_with_wrong_http_verb() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .get().uri("/api/v1/tokens")
            .headers(
                h -> h.setBasicAuth(
                    userRequestCreate.email(),
                    userRequestCreate.password()
                )
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            // Make an assertion about the scheme, but not about the parameters that follow it.
            // (This assertion is focused on which `SecurityFilterChain` handles the request.)
            .expectHeader().valueMatches(
                "WWW-Authenticate",
                "Bearer( .*)?"
            )
            // Make an assertion about both the scheme, and the parameters that follow it.
            .expectHeader().valueEquals(
                "WWW-Authenticate",
                "Bearer resource_metadata=\"http://localhost/.well-known/oauth-protected-resource\""
            )
        ;
    }

    /*
    `GET /api/v1/tokens` with a valid Bearer token
    should result in a 405 HTTP response,
    which shows that the request passes the `SecurityFilterChain` for Bearer Auth
    and reaches «Spring MVC» (which supports only `POST` for this path).
    */
    @Test
    void create_10_with_wrong_http_verb() {
        // Arrange.
        UserRequestCreate userRequestCreate = new UserRequestCreate(
            "test-" + "jd",
            "test-" + "john.doe@protonmail.com",
            "test-" + "123"
        );
        UserResponseCreate userResponseCreate = Utilities.createUser(
            restTestClient,
            userRequestCreate
        );

        String accessToken = Utilities.obtainAccessToken(
            restTestClient,
            userRequestCreate.email(),
            userRequestCreate.password()
        );

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .get().uri("/api/v1/tokens")
            .headers(
                h -> h.setBearerAuth(accessToken)
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.METHOD_NOT_ALLOWED)
            .expectHeader().valueEquals("Allow", "POST")
        ;
    }

}

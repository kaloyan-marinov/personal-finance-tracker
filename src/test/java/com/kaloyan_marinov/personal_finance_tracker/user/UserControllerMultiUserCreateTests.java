package com.kaloyan_marinov.personal_finance_tracker.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.transaction.annotation.Transactional;

import com.kaloyan_marinov.personal_finance_tracker.Utilities;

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
class UserControllerMultiUserCreateTests {

    @Autowired
    private RestTestClient restTestClient;

    /**
     * Attempting to create a user with a username that is already taken
     * should be rejected.
     */
    @Test
    void create_1() {
        // Arrange.
        String jdUsername = "jd";
        String jdEmail = "john.doe@protonmail.com";
        String jdPassword = "123";

        UserRequestCreate jdUserRequestCreate = new UserRequestCreate(
            jdUsername,
            jdEmail,
            jdPassword
        );

        UserResponseCreate jdUserResponseCreate = Utilities.createUser(
            restTestClient,
            jdUserRequestCreate
        );

        String msEmail = "mary.smith@protonmail.com";
        String msPassword = "456";

        UserRequestCreate conflictingUserRequestCreate = new UserRequestCreate(
            jdUsername,
            msEmail,
            msPassword
        );

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/users")
            .body(conflictingUserRequestCreate)
            .exchange()
        ;

        // Assert.
        String expectedBodyJSON =
            """
            {
                "error": "username is already taken"
            }
            """
        ;

        responseSpec
            .expectStatus().isEqualTo(HttpStatus.CONFLICT)
            .expectBody().json(
                expectedBodyJSON,
                JsonCompareMode.STRICT
            )
        ;
    }

    /**
     * Attempting to create a user with an email that is already taken
     * should be rejected.
     */
    @Test
    void create_2() {
        // Arrange.
        String jdUsername = "jd";
        String jdEmail = "john.doe@protonmail.com";
        String jdPassword = "123";

        UserRequestCreate jdUserRequestCreate = new UserRequestCreate(
            jdUsername,
            jdEmail,
            jdPassword
        );

        UserResponseCreate jdUserResponseCreate = Utilities.createUser(
            restTestClient,
            jdUserRequestCreate
        );

        String msUsername = "ms";
        String msPassword = "456";

        UserRequestCreate conflictingUserRequestCreate = new UserRequestCreate(
            msUsername,
            jdEmail,
            msPassword
        );

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/api/v1/users")
            .body(conflictingUserRequestCreate)
            .exchange()
        ;

        // Assert.
        String expectedBodyJSON =
            """
            {
                "error": "email is already taken"
            }
            """
        ;

        responseSpec
            .expectStatus().isEqualTo(HttpStatus.CONFLICT)
            .expectBody().json(
                expectedBodyJSON,
                JsonCompareMode.STRICT
            )
        ;
    }
}

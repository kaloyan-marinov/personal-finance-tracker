package com.kaloyan_marinov.personal_finance_tracker.endpoint_index;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.json.JsonCompareMode;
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
class EndpointIndexControllerTests {

    private static final String EXPECTED_INDEX = """
        [
          {
            "authentication": "no authentication required",
            "description": "Register/Create a user",
            "method": "POST",
            "path": "/api/v1/users",
            "queryParameters": []
          },
          {
            "authentication": "Basic Auth required",
            "description": "Delete a user",
            "method": "DELETE",
            "path": "/api/v1/users/{id}",
            "queryParameters": []
          },
          {
            "authentication": "Basic Auth required",
            "description": "Request a token",
            "method": "POST",
            "path": "/api/v1/tokens",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Create a transaction",
            "method": "POST",
            "path": "/api/v1/transactions",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Retrieve transactions",
            "method": "GET",
            "path": "/api/v1/transactions",
            "queryParameters": [
              {
                "name": "pageNumber",
                "required": false
              },
              {
                "name": "pageSize",
                "required": false
              }
            ]
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Retrieve a single transaction",
            "method": "GET",
            "path": "/api/v1/transactions/{id}",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Update a single transaction",
            "method": "PUT",
            "path": "/api/v1/transactions/{id}",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Delete a single transaction",
            "method": "DELETE",
            "path": "/api/v1/transactions/{id}",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Compute totals",
            "method": "GET",
            "path": "/api/v1/totals",
            "queryParameters": [
              {
                "name": "year",
                "required": true
              },
              {
                "name": "currency",
                "required": false
              }
            ]
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Create a single exchange rate",
            "method": "POST",
            "path": "/api/v1/exchange-rates",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Retrieve exchange rates",
            "method": "GET",
            "path": "/api/v1/exchange-rates",
            "queryParameters": [
              {
                "name": "pageNumber",
                "required": false
              },
              {
                "name": "pageSize",
                "required": false
              }
            ]
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Retrieve a single exchange rate",
            "method": "GET",
            "path": "/api/v1/exchange-rates/{year}/{sourceCurrency}/{targetCurrency}",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Update a single exchange rate",
            "method": "PUT",
            "path": "/api/v1/exchange-rates/{year}/{sourceCurrency}/{targetCurrency}",
            "queryParameters": []
          },
          {
            "authentication": "Bearer Auth required",
            "description": "Delete a single exchange rate",
            "method": "DELETE",
            "path": "/api/v1/exchange-rates/{year}/{sourceCurrency}/{targetCurrency}",
            "queryParameters": []
          }
        ]
        """;

    @Autowired
    private RestTestClient restTestClient;

    /*
    `GET /` without credentials
    should result in a 200 HTTP response, whose body is the «endpoint index».
    */
    @Test
    void retrieveEndpointIndex_1() {
        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .get().uri("/")
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.OK)
            .expectHeader().contentType(MediaType.APPLICATION_JSON)
            .expectBody().json(
                EXPECTED_INDEX,
                JsonCompareMode.STRICT
            )
        ;
    }

    /*
    `GET /` with an invalid Bearer token
    should result in a 401 HTTP response with `WWW-Authenticate` starting with `Bearer`,
    because `BearerTokenAuthenticationFilter` rejects the token
    before the `permitAll()` rule is ever applied
    (same as `POST /api/v1/users`).
    */
    @Test
    void retrieveEndpointIndex_2() {
        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .get().uri("/")
            .headers(
                h -> h.setBearerAuth("invalid-token")
            )
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            .expectHeader().valueMatches(
                "WWW-Authenticate",
                "Bearer( .*)?"
            )
        ;
    }

    /*
    A non-`GET` request to `/` without credentials
    should result in a 401 HTTP response with `WWW-Authenticate` starting with `Bearer`,
    because only `GET /` is permitted without credentials.
    */
    @Test
    void retrieveEndpointIndex_3_with_wrong_http_verb() {
        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .post().uri("/")
            .exchange()
        ;

        // Assert.
        responseSpec
            .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
            .expectHeader().valueEquals(
                "WWW-Authenticate",
                "Bearer resource_metadata=\"http://localhost/.well-known/oauth-protected-resource\""
            )
        ;
    }

}

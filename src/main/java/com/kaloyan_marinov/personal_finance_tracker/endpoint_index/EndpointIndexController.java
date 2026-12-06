package com.kaloyan_marinov.personal_finance_tracker.endpoint_index;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/*
This list must be kept in sync
with the controllers and with the matchers in `SecurityConfig`;
`EndpointIndexSynchronizationTests` fails the build when it drifts out of sync with either.
*/
@RestController
public class EndpointIndexController {

    public static final String NO_AUTHENTICATION = "no authentication required";
    public static final String BASIC_AUTH = "Basic Auth required";
    public static final String BEARER_AUTH = "Bearer Auth required";

    private static final List<EndpointIndexQueryParameter> PAGINATION_QUERY_PARAMETERS = List.of(
        new EndpointIndexQueryParameter("pageNumber", false),
        new EndpointIndexQueryParameter("pageSize", false)
    );

    private static final String EXCHANGE_RATE_PATH =
        "/api/v1/exchange-rates/{year}/{sourceCurrency}/{targetCurrency}"
    ;

    private static final List<EndpointIndexEntry> ENTRIES = List.of(
        new EndpointIndexEntry(
            NO_AUTHENTICATION,
            "Register/Create a user",
            "POST",
            "/api/v1/users",
            List.of()
        ),

        new EndpointIndexEntry(
            BASIC_AUTH,
            "Delete a user",
            "DELETE",
            "/api/v1/users/{id}",
            List.of()
        ),
        new EndpointIndexEntry(
            BASIC_AUTH,
            "Request a token",
            "POST",
            "/api/v1/tokens",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Create a transaction",
            "POST",
            "/api/v1/transactions",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Retrieve transactions",
            "GET",
            "/api/v1/transactions",
            PAGINATION_QUERY_PARAMETERS
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Retrieve a single transaction",
            "GET",
            "/api/v1/transactions/{id}",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Update a single transaction",
            "PUT",
            "/api/v1/transactions/{id}",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Delete a single transaction",
            "DELETE",
            "/api/v1/transactions/{id}",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Compute totals",
            "GET",
            "/api/v1/totals",
            List.of(
                new EndpointIndexQueryParameter("year", true),
                new EndpointIndexQueryParameter("currency", false)
            )
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Create a single exchange rate",
            "POST",
            "/api/v1/exchange-rates",
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Retrieve exchange rates",
            "GET",
            "/api/v1/exchange-rates",
            PAGINATION_QUERY_PARAMETERS
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Retrieve a single exchange rate",
            "GET",
            EXCHANGE_RATE_PATH,
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Update a single exchange rate",
            "PUT",
            EXCHANGE_RATE_PATH,
            List.of()
        ),
        new EndpointIndexEntry(
            BEARER_AUTH,
            "Delete a single exchange rate",
            "DELETE",
            EXCHANGE_RATE_PATH,
            List.of()
        )
    );

    @GetMapping("/")
    public ResponseEntity<List<EndpointIndexEntry>> retrieveEndpointIndex() {
        return ResponseEntity
            .status(HttpStatus.OK)
            .body(ENTRIES)
        ;
    }

}

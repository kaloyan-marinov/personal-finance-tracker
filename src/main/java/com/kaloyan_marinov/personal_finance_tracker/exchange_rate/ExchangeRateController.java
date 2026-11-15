package com.kaloyan_marinov.personal_finance_tracker.exchange_rate;

import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.kaloyan_marinov.personal_finance_tracker.common.ConstantsForPagination;
import com.kaloyan_marinov.personal_finance_tracker.common.PaginatedResponse;
import com.kaloyan_marinov.personal_finance_tracker.user.UserNotFoundException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

// An exchange rate is addressed by its natural key, `{year}/{sourceCurrency}/{targetCurrency}`,
// which plays the role that `{id}` plays for transactions.
//
// The `sourceCurrency` and `targetCurrency` path variables
// must match the same `@Pattern` as
// the corresponding fields of the `@RequestBody`-annotated arguments;
// the reason why this extra caution is worthwhile is as follows:
// - `eur` would match no row on an H2 database;
// - `eur` could match `EUR` on a MySQL database
//   (if that database has been created with case-insensitive collation);
// consequently,
// validating the values up-front makes the result independent of the database.
@RestController
@RequestMapping("/api/v1/exchange-rates")
public class ExchangeRateController {

    private final ExchangeRateService exchangeRateService;

    public ExchangeRateController(
        ExchangeRateService exchangeRateService
    ) {
        this.exchangeRateService = exchangeRateService;
    }

    // The return type is `ResponseEntity<?>`,
    // because the body is either the created `ExchangeRateResponse` or an error.
    @PostMapping("")
    public ResponseEntity<?> create(
        @Valid @RequestBody ExchangeRateRequestCreate exchangeRateRequestCreate,
        Authentication authentication
    ) {
        /*
        An alternative implementation would be
        to replace the `Authentication authentication` parameter with `@AuthenticationPrincipal Jwt jwt`
        and to replace the following 6 lines with
        `Long userId = jwt.getClaim("userId");`.

        That works because,
        after a successful Bearer authentication,
        «Spring Security» stores a `JwtAuthenticationToken` whose principal is the `Jwt` itself,
        and `@AuthenticationPrincipal` resolves the parameter from that principal.
        */
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new IllegalStateException("expected a JWT-based authentication");
        }
        JwtAuthenticationToken jwtAuthToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthToken.getToken();
        Long userId = jwt.getClaim("userId");

        ExchangeRateResponse erResponse;
        try {
            erResponse = exchangeRateService.create(
                userId,
                exchangeRateRequestCreate
            );
        } catch (UserNotFoundException exc) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(
                    Map.of(
                        "error", "unauthorized to create an exchange rate"
                    )
                )
            ;
        } catch (ExchangeRateAlreadyExistsException exc) {
            return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(
                    Map.of(
                        "error", "Exchange rate already exists"
                    )
                )
            ;
        }

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(erResponse)
        ;
    }

    @GetMapping("/{year}/{sourceCurrency}/{targetCurrency}")
    public ResponseEntity<ExchangeRateResponse> retrieveOne(
        @PathVariable Integer year,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String sourceCurrency,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String targetCurrency,
        Authentication authentication
    ) {
        /*
        An alternative implementation would be
        to replace the `Authentication authentication` parameter with `@AuthenticationPrincipal Jwt jwt`
        and to replace the following 6 lines with
        `Long userId = jwt.getClaim("userId");`.

        That works because,
        after a successful Bearer authentication,
        «Spring Security» stores a `JwtAuthenticationToken` whose principal is the `Jwt` itself,
        and `@AuthenticationPrincipal` resolves the parameter from that principal.
        */
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new IllegalStateException("expected a JWT-based authentication");
        }
        JwtAuthenticationToken jwtAuthToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthToken.getToken();
        Long userId = jwt.getClaim("userId");

        Optional<ExchangeRateResponse> optionalExchangeRateResponse = exchangeRateService.retrieveOne(
            userId,
            year,
            sourceCurrency,
            targetCurrency
        );

        ExchangeRateResponse erResponse = optionalExchangeRateResponse.orElse(null);

        if (erResponse == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(erResponse)
        ;
    }

    @GetMapping("")
    public ResponseEntity<PaginatedResponse<ExchangeRateResponse>> retrieveAll(
        Authentication authentication,
        @RequestParam(defaultValue = "" + ConstantsForPagination.PAGE_NUMBER_DEFAULT)
        @Min(ConstantsForPagination.PAGE_NUMBER_MIN)
        int pageNumber,
        @RequestParam(defaultValue = "" + ConstantsForPagination.PAGE_SIZE_DEFAULT)
        @Min(ConstantsForPagination.PAGE_SIZE_MIN)
        @Max(ConstantsForPagination.PAGE_SIZE_MAX)
        int pageSize
    ) {
        /*
        An alternative implementation would be
        to replace the `Authentication authentication` parameter with `@AuthenticationPrincipal Jwt jwt`
        and to replace the following 6 lines with
        `Long userId = jwt.getClaim("userId");`.

        That works because,
        after a successful Bearer authentication,
        «Spring Security» stores a `JwtAuthenticationToken` whose principal is the `Jwt` itself,
        and `@AuthenticationPrincipal` resolves the parameter from that principal.
        */
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new IllegalStateException("expected a JWT-based authentication");
        }
        JwtAuthenticationToken jwtAuthToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthToken.getToken();
        Long userId = jwt.getClaim("userId");

        String nameOfEntityProperty = "id";
        Pageable pageable = PageRequest.of(
            pageNumber,
            pageSize,
            Sort.by(nameOfEntityProperty)
        );

        PaginatedResponse<ExchangeRateResponse> paginatedResponse = exchangeRateService.retrieveAll(
            userId,
            pageable
        );

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(paginatedResponse)
        ;
    }

    // Only `sourceToTargetFactor` changes;
    // a missing rate is not created (404 instead).
    @PutMapping("/{year}/{sourceCurrency}/{targetCurrency}")
    public ResponseEntity<ExchangeRateResponse> update(
        @PathVariable Integer year,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String sourceCurrency,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String targetCurrency,
        @Valid @RequestBody ExchangeRateRequestUpdate exchangeRateRequestUpdate,
        Authentication authentication
    ) {
        /*
        An alternative implementation would be
        to replace the `Authentication authentication` parameter with `@AuthenticationPrincipal Jwt jwt`
        and to replace the following 6 lines with
        `Long userId = jwt.getClaim("userId");`.

        That works because,
        after a successful Bearer authentication,
        «Spring Security» stores a `JwtAuthenticationToken` whose principal is the `Jwt` itself,
        and `@AuthenticationPrincipal` resolves the parameter from that principal.
        */
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new IllegalStateException("expected a JWT-based authentication");
        }
        JwtAuthenticationToken jwtAuthToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthToken.getToken();
        Long userId = jwt.getClaim("userId");

        Optional<ExchangeRateResponse> optionalExchangeRateResponse = exchangeRateService.update(
            userId,
            year,
            sourceCurrency,
            targetCurrency,
            exchangeRateRequestUpdate
        );

        ExchangeRateResponse erResponse = optionalExchangeRateResponse.orElse(null);

        if (erResponse == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(erResponse)
        ;
    }

    @DeleteMapping("/{year}/{sourceCurrency}/{targetCurrency}")
    public ResponseEntity<Void> delete(
        @PathVariable Integer year,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String sourceCurrency,
        @PathVariable @Pattern(regexp = "^[A-Z]{3}$") String targetCurrency,
        Authentication authentication
    ) {
        /*
        An alternative implementation would be
        to replace the `Authentication authentication` parameter with `@AuthenticationPrincipal Jwt jwt`
        and to replace the following 6 lines with
        `Long userId = jwt.getClaim("userId");`.

        That works because,
        after a successful Bearer authentication,
        «Spring Security» stores a `JwtAuthenticationToken` whose principal is the `Jwt` itself,
        and `@AuthenticationPrincipal` resolves the parameter from that principal.
        */
        if (!(authentication instanceof JwtAuthenticationToken)) {
            throw new IllegalStateException("expected a JWT-based authentication");
        }
        JwtAuthenticationToken jwtAuthToken = (JwtAuthenticationToken) authentication;
        Jwt jwt = jwtAuthToken.getToken();
        Long userId = jwt.getClaim("userId");

        boolean successfulDeletion = exchangeRateService.delete(
            userId,
            year,
            sourceCurrency,
            targetCurrency
        );

        if (!successfulDeletion) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}

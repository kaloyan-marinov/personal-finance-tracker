package com.kaloyan_marinov.personal_finance_tracker.transaction;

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

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(
        TransactionService transactionService
    ) {
        this.transactionService = transactionService;
    }

    @PostMapping("")
    public ResponseEntity<?> create(
        @Valid @RequestBody TransactionRequest transactionRequest,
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

        TransactionResponse transactionResponse;
        try {
            transactionResponse = transactionService.create(
                userId,
                transactionRequest
            );
        } catch (UserNotFoundException exc) {
            return ResponseEntity
                .status(HttpStatus.UNAUTHORIZED)
                .body(
                    Map.of(
                        "error", "unauthorized to create a transaction"
                    )
                )
            ;
        }

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(transactionResponse)
        ;
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> retrieveOne(
        @PathVariable Long id,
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

        Optional<TransactionResponse> optionalTransactionResponse = transactionService.retrieveOne(
            userId,
            id
        );

        TransactionResponse transactionResponse = optionalTransactionResponse.orElse(null);

        if (transactionResponse == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(transactionResponse)
        ;
    }

    @GetMapping("")
    public ResponseEntity<PaginatedResponse<TransactionResponse>> retrieveAll(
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

        PaginatedResponse<TransactionResponse> paginatedResponse = transactionService.retrieveAll(
            userId,
            pageable
        );

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(paginatedResponse)
        ;
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody TransactionRequest transactionRequest,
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

        Optional<TransactionResponse> optionalTransactionResponse = transactionService.update(
            userId,
            id,
            transactionRequest
        );

        TransactionResponse transactionResponse = optionalTransactionResponse.orElse(null);

        if (transactionResponse == null) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(transactionResponse)
        ;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
        @PathVariable Long id,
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

        boolean successfulDeletion = transactionService.delete(
            userId,
            id
        );

        if (!successfulDeletion) {
            return new ResponseEntity<>(HttpStatus.NOT_FOUND);
        }

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}

package com.kaloyan_marinov.personal_finance_tracker.totals;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Pattern;

@RestController
@RequestMapping("/api/v1/totals")
public class TotalsController {

    private final TotalsService totalsService;

    public TotalsController(TotalsService totalsService) {
        this.totalsService = totalsService;
    }

    // The return type is `ResponseEntity<?>`,
    // because the body is either a `TotalsResponse` or an error.
    @GetMapping("")
    public ResponseEntity<?> computeTotals(
        @RequestParam Integer year,
        // (
        // Spring validates `@Pattern` on a `@RequestParam` without `@Validated`,
        // and reports a violation as a `HandlerMethodValidationException`.
        // A missing `currency` is `null`, which `@Pattern` accepts.
        // )
        @RequestParam(required = false) @Pattern(regexp = "^[A-Z]{3}$") String currency,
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

        TotalsResponse totalsResponse;
        try {
            totalsResponse = totalsService.computeTotals(
                userId,
                year,
                currency
            );
        } catch (MissingExchangeRatesException exc) {
            List<MissingExchangeRate> missingExchangeRates = exc.getMissingExchangeRates();

            return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_CONTENT)
                .body(
                    Map.of(
                        "error", "Missing exchange rates",
                        "missingExchangeRates", missingExchangeRates
                    )
                )
            ;
        }

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(totalsResponse)
        ;
    }

}

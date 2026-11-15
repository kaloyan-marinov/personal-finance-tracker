package com.kaloyan_marinov.personal_finance_tracker.token;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/tokens")
public class TokenController {

    private final TokenService tokenService;

    public TokenController(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @PostMapping("")
    public ResponseEntity<TokenResponse> create(
        Authentication authentication
    ) {
        String email = authentication.getName();

        TokenResponse tokenResponse = tokenService.create(email);

        return ResponseEntity
            .status(HttpStatus.OK)
            .body(tokenResponse)
        ;
    }

}

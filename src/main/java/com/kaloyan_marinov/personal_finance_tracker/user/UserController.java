package com.kaloyan_marinov.personal_finance_tracker.user;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(
        UserService userService
    ) {
        this.userService = userService;
    }

    @PostMapping("")
    public ResponseEntity<?> create(
        @Valid @RequestBody UserRequestCreate userRequestCreate
    ) {
        UserResponseCreate userResponseCreate;

        try {
            userResponseCreate = userService.create(userRequestCreate);
        } catch (UserCreateUsernameTakenException exc) {
            return buildErrorResponse(
                HttpStatus.CONFLICT,
                "username is already taken"
            );
        } catch (UserCreateEmailTakenException exc) {
            return buildErrorResponse(
                HttpStatus.CONFLICT,
                "email is already taken"
            );
        } catch (UserCreateUsernameOrEmailTakenException exc) {
            return buildErrorResponse(
                HttpStatus.CONFLICT,
                "username or email is already taken"
            );
        }

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(userResponseCreate)
        ;
    }

    private static ResponseEntity<Map<String, String>> buildErrorResponse(
        HttpStatus httpStatus,
        String message
    ) {
        return ResponseEntity
            .status(httpStatus)
            .body(
                Map.of(
                    "error", message
                )
            )
        ;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
        @PathVariable Long id,
        Authentication authentication
    ) {
        String email = authentication.getName();

        try {
            userService.delete(
                id,
                email
            );
        } catch (UserDeleteAnotherUserException exc) {
            return buildErrorResponse(
                HttpStatus.FORBIDDEN,
                "not allowed to delete a user other than the authenticated one"
            );
        } catch (UserDeleteStillHaveTransactionsException exc) {
            return buildErrorResponse(
                HttpStatus.CONFLICT,
                "unable to delete your user, because you still have transactions"
            );
        } catch (UserDeleteStillHaveExchangeRatesException exc) {
            return buildErrorResponse(
                HttpStatus.CONFLICT,
                "unable to delete your user, because you still have exchange rates"
            );
        }

        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }
}

package com.kaloyan_marinov.personal_finance_tracker.user;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaloyan_marinov.personal_finance_tracker.exchange_rate.ExchangeRateRepository;
import com.kaloyan_marinov.personal_finance_tracker.transaction.TransactionRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final TransactionRepository transactionRepository;
    private final ExchangeRateRepository exchangeRateRepository;

    public UserService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        TransactionRepository transactionRepository,
        ExchangeRateRepository exchangeRateRepository
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;

        this.transactionRepository = transactionRepository;
        this.exchangeRateRepository = exchangeRateRepository;
    }

    @Transactional
    public UserResponseCreate create(
        UserRequestCreate userRequestCreate
    ) {
        boolean usernameTaken = userRepository.existsByUsername(
            userRequestCreate.username()
        );
        if (usernameTaken) {
            throw new UserCreateUsernameTakenException();
        }

        boolean emailExists = userRepository.existsByEmail(
            userRequestCreate.email()
        );
        if (emailExists) {
            throw new UserCreateEmailTakenException();
        }

        String passwordHash = this.passwordEncoder.encode(
            userRequestCreate.password()
        );
        User u = new User(
            userRequestCreate.username(),
            userRequestCreate.email(),
            passwordHash
        );

        User createdUser;
        try {
            createdUser = userRepository.save(u);
        } catch (DataIntegrityViolationException e) {
            /*
            This block of code is executed
            upon every violation of data integrity,
            which includes but is not limited to
            a `NOT NULL` violation;
            two concurrent attempts to insert the same username or email;
            etc.
            */
            if (!isUniqueConstraintViolation(e)) {
                // Any other kind of integrity violation is a bug,
                // so it is re-thrown.
                throw e;
            }

            /*
            This is reached
            only if another attempt to insert the same username or email is made
            *after* all of the `.existsBy...` checks above have passed.
            (
            For example,

            if two requests attempting to insert the same username or email
            reach the application concurrently/simultaneously (= at the same time),
            each of those requests passes the `.existsBy...` checks above;

            but the `.save` call from only one request will have been accepted by the database,
            whereas the other one will have fallen through to this block of code.
            )
            */

            throw new UserCreateUsernameOrEmailTakenException();
        }

        UserResponseCreate userResponseCreate = new UserResponseCreate(
            createdUser.getId(),
            createdUser.getUsername(),
            createdUser.getEmail()
        );

        return userResponseCreate;
    }

    private static boolean isUniqueConstraintViolation(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof ConstraintViolationException cve) {
                return cve.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE;
            }
        }
        return false;
    }

    @Transactional
    public void delete(
        long userId,
        String emailOfAuthenticatedUser
    ) {
        User authenticatedUser = userRepository
            .findByEmail(emailOfAuthenticatedUser)
            .orElseThrow(() -> new IllegalArgumentException(emailOfAuthenticatedUser))
        ;

        if (!authenticatedUser.getId().equals(userId)) {
            throw new UserDeleteAnotherUserException();
        }

        if (transactionRepository.existsByUserId(userId)) {
            throw new UserDeleteStillHaveTransactionsException();
        }

        if (exchangeRateRepository.existsByUserId(userId)) {
            throw new UserDeleteStillHaveExchangeRatesException();
        }

        userRepository.delete(authenticatedUser);
    }

}

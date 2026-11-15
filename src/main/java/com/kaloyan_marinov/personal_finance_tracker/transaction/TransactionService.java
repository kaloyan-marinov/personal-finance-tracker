package com.kaloyan_marinov.personal_finance_tracker.transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.kaloyan_marinov.personal_finance_tracker.common.PaginatedResponse;
import com.kaloyan_marinov.personal_finance_tracker.common.PaginationInfo;
import com.kaloyan_marinov.personal_finance_tracker.user.UserNotFoundException;
import com.kaloyan_marinov.personal_finance_tracker.user.UserRepository;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public TransactionService(
        TransactionRepository transactionRepository,
        UserRepository userRepository
    ) {
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public TransactionResponse create(
        Long userId,
        TransactionRequest transactionRequest
    ) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException();
        }

        Transaction t = new Transaction();
        t.setUser(
            /*
            (The user's existence is checked separately above, via `existsById`.)

            The following returns a proxy that holds only the ID, without running a SELECT;
            that's all Hibernate needs to write `user_id`.
            */
            userRepository.getReferenceById(userId)
        );

        t.setYear(transactionRequest.year());
        t.setAmount(transactionRequest.amount());
        t.setCurrency(transactionRequest.currency());
        t.setDescription(transactionRequest.description());
        Transaction createdTransaction = transactionRepository.save(t);

        TransactionResponse transactionResponse = new TransactionResponse(
            createdTransaction.getId(),
            createdTransaction.getYear(),
            createdTransaction.getAmount(),
            createdTransaction.getCurrency(),
            createdTransaction.getDescription()
        );

        return transactionResponse;
    }

    @Transactional(readOnly = true)
    public TransactionResponse retrieveOne(
        Long userId,
        Long transactionId
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );
        Transaction transaction = optionalTransaction.orElseThrow(
            () -> new TransactionNotFoundException()
        );

        TransactionResponse transactionResponse = new TransactionResponse(
            transaction.getId(),
            transaction.getYear(),
            transaction.getAmount(),
            transaction.getCurrency(),
            transaction.getDescription()
        );

        return transactionResponse;
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<TransactionResponse> retrieveAll(
        Long userId,
        Pageable pageable
    ) {
        Page<Transaction> pageOfTransactions = transactionRepository.findAllByUserId(
            userId,
            pageable
        );

        List<TransactionResponse> transactionResponses = new ArrayList<>();
        for (Transaction t : pageOfTransactions.getContent()) {
            TransactionResponse trR = new TransactionResponse(
                t.getId(),
                t.getYear(),
                t.getAmount(),
                t.getCurrency(),
                t.getDescription()
            );
            transactionResponses.add(trR);
        }

        PaginatedResponse<TransactionResponse> paginatedResponse = new PaginatedResponse<>(
            transactionResponses,
            new PaginationInfo(
                pageOfTransactions.getTotalElements(),
                pageable.getPageNumber(),
                pageable.getPageSize()
            )
        );

        return paginatedResponse;
    }

    /*
    Although the following method does NOT make a call to `transactionRepository.save(...)`,
    its annotation causes
    all entities changed within the «JPA transaction»
    to apply their changes to their corresponding rows (in the database).

    More concretely,
    those actions are performed
    (by Hibernate's «dirty checking» mechanism)
    at «flush time» (by default: right before the «JPA transaction» gets committed).
    */
    @Transactional
    public TransactionResponse update(
        Long userId,
        Long transactionId,
        TransactionRequest transactionRequest
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );
        Transaction t = optionalTransaction.orElseThrow(
            () -> new TransactionNotFoundException()
        );

        t.setYear(transactionRequest.year());
        t.setAmount(transactionRequest.amount());
        t.setCurrency(transactionRequest.currency());
        t.setDescription(transactionRequest.description());

        TransactionResponse transactionResponse = new TransactionResponse(
            t.getId(),
            t.getYear(),
            t.getAmount(),
            t.getCurrency(),
            t.getDescription()
        );

        return transactionResponse;
    }

    @Transactional
    public void delete(
        Long userId,
        Long transactionId
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );
        Transaction t = optionalTransaction.orElseThrow(
            () -> new TransactionNotFoundException()
        );

        transactionRepository.delete(t);
    }

}

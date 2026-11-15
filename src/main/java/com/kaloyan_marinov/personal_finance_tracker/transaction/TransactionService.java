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
    public Optional<TransactionResponse> retrieveOne(
        Long userId,
        Long transactionId
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );

        if (optionalTransaction.isEmpty()) {
            return Optional.empty();
        }
        Transaction transaction = optionalTransaction.get();

        TransactionResponse transactionResponse = new TransactionResponse(
            transaction.getId(),
            transaction.getYear(),
            transaction.getAmount(),
            transaction.getCurrency(),
            transaction.getDescription()
        );
        return Optional.of(transactionResponse);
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
    [INTRODUCTION]

    At first sight, one may be surprised to see that
    the following method does NOT make a call to `transactionRepository.save(...)`.
    Despite that,
    this method causes the changed `Transaction` entity
    to apply all its changes to its corresponding row (in the associated database table).

    The reason why that works is as follows.
    The changed `Transaction` entity is managed inside a «JPA transaction»
    (due to the annotation applied to the following method),
    which causes Hibernate's «dirty checking» mechanism to issue an `UPDATE` statement to the DB
    at «flush time» (by default: right before the «JPA transaction» gets committed).

    Caveats (more useful than the background theory):

        - The above works only because
          the `Transaction` entity is loaded inside this method's «JPA transaction».
          If this method were refactored to accept an entity loaded elsewhere
          (i.e. a «detached entity»),
          its changes would be silently lost.

        - `@Transactional` takes effect only when this method is called through the Spring proxy.
          A call to this method from another method of this same class («self-invocation»)
          bypasses the proxy and, hence, this method's `@Transactional`.
          Unless the calling method already runs inside a «JPA transaction»,
          the loaded entity becomes detached as soon as the repository call returns,
          and the changes are silently lost.

        - DB errors (e.g. constraint violations) surface at «flush time»,
          i.e. after this method's body has returned
          (and has already built its `TransactionResponse`).
          The caller still receives the exception,
          but its stack trace will not point at the setter calls (and can therefore be confusing).

        - The `TransactionResponse` is built from the entity before the `UPDATE` is issued.
          That is fine as long as `Transaction` has no DB-/flush-generated attributes;
          if one gets added (e.g. a `@Version` or an `@UpdateTimestamp` field),
          the response will contain its old value.



    [EXPLANATION]

    https://docs.hibernate.org/stable/orm/userguide/html_single/#flushing-order

    [Hibernate supports 2 «dirty checking» mechanisms]
    (:= [mechanisms] responsible for determining
    if a «managed entity» has been modified since it was first loaded.)

        https://docs.hibernate.org/stable/orm/userguide/html_single/#BytecodeEnhancement-dirty-tracking

        «diff-based dirty calculation» for determining which entities in a «persistence context» have changed

        Hibernate would keep track of
        the last known state of an entity in regards to the database
        (typically the last read or write).
        Then, as part of «flushing» the «persistence context»,
        Hibernate would walk every entity associated with the «persistence context»
        and check its current state against that "last known database state".


        https://docs.hibernate.org/stable/orm/userguide/html_single/#BytecodeEnhancement-dirty-tracking

        «In-line dirty tracking» aka «bytecode-enhanced dirty tracking»

        Hibernate will manipulate the bytecode of your classes
        to add "dirty tracking" directly to the entity,
        allowing the entity itself to keep track of which of its attributes have changed.
        During the «flush time»,
        Hibernate asks your entity what has changed
        rather than having to perform the state-diff calculations.



    This project's `pom.xml` has no `hibernate-enhance-maven-plugin`,
    so it uses the diff-based «dirty checking» mechanism.



    https://docs.hibernate.org/stable/orm/userguide/html_single/#pc

    Both the `org.hibernate.Session` API and `jakarta.persistence.EntityManager` API
    represent a context for dealing with persistent data.
    This concept is called a «persistence context».

    Persistent data has a state in relation to
    both a «persistence context» and the underlying database.

        `transient`: ...

        `managed` or `persistent`: ...

        `detached`: ...

        `removed`: ...

    Much of [the above-mentioned APIs'] methods
    deal with moving entities among these states.



    https://docs.hibernate.org/stable/orm/userguide/html_single/#flushing

    «Flushing» is the process of synchronizing
    the state of the «persistence context» with the underlying database.
    The [above-mentioned APIs] expose a set of methods,
    through which the application developer can change the persistent state of an entity.

    The «persistence context» acts as a transactional write-behind cache,
    queuing any entity state change.

        Like any write-behind cache,
        changes are first applied in-memory
        and synchronized with the database during the «flush time».

        The flush operation takes every entity state change
        and translates it to an `INSERT`, `UPDATE` or `DELETE` statement.
    */
    @Transactional
    public Optional<TransactionResponse> update(
        Long userId,
        Long transactionId,
        TransactionRequest transactionRequest
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );

        if (optionalTransaction.isPresent()) {
            Transaction t = optionalTransaction.get();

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
            return Optional.of(transactionResponse);
        }

        return Optional.empty();
    }

    @Transactional
    public boolean delete(
        Long userId,
        Long transactionId
    ) {
        Optional<Transaction> optionalTransaction = transactionRepository.findByIdAndUserId(
            transactionId,
            userId
        );

        if (optionalTransaction.isEmpty()) {
            return false;
        }

        Transaction t = optionalTransaction.get();

        transactionRepository.delete(t);

        return true;
    }

}

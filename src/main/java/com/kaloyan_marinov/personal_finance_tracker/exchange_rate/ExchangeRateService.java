package com.kaloyan_marinov.personal_finance_tracker.exchange_rate;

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
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final UserRepository userRepository;

    public ExchangeRateService(
        ExchangeRateRepository exchangeRateRepository,
        UserRepository userRepository
    ) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ExchangeRateResponse create(
        Long userId,
        ExchangeRateRequestCreate exchangeRateRequestCreate
    ) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException();
        }

        // `uq_exchange_rates_user_id_year_currencies` remains the guarantee
        // (e.g. for writes that bypass the endpoints);
        // this check merely gives the client a 409 rather than a database error.
        boolean exists = exchangeRateRepository.existsByUserIdAndYearAndSourceCurrencyAndTargetCurrency(
            userId,
            exchangeRateRequestCreate.year(),
            exchangeRateRequestCreate.sourceCurrency(),
            exchangeRateRequestCreate.targetCurrency()
        );

        if (exists) {
            throw new ExchangeRateAlreadyExistsException();
        }

        ExchangeRate er = new ExchangeRate(
            exchangeRateRequestCreate.year(),
            exchangeRateRequestCreate.sourceCurrency(),
            exchangeRateRequestCreate.targetCurrency(),
            exchangeRateRequestCreate.sourceToTargetFactor()
        );
        er.setUser(
            /*
            (The user's existence is checked separately above, via `existsById`.)

            The following returns a proxy that holds only the ID, without running a SELECT;
            that's all Hibernate needs to write `user_id`.
            */
            userRepository.getReferenceById(userId)
        );
        exchangeRateRepository.save(er);

        ExchangeRateResponse erResponse = new ExchangeRateResponse(
            er.getId(),
            er.getYear(),
            er.getSourceCurrency(),
            er.getTargetCurrency(),
            er.getSourceToTargetFactor()
        );

        return erResponse;
    }

    @Transactional(readOnly = true)
    public Optional<ExchangeRateResponse> retrieveOne(
        Long userId,
        Integer year,
        String sourceCurrency,
        String targetCurrency
    ) {
        Optional<ExchangeRate> optionalExchangeRate = exchangeRateRepository
            .findByUserIdAndYearAndSourceCurrencyAndTargetCurrency(
                userId,
                year,
                sourceCurrency,
                targetCurrency
            )
        ;

        if (optionalExchangeRate.isEmpty()) {
            return Optional.empty();
        }
        ExchangeRate er = optionalExchangeRate.get();

        ExchangeRateResponse erResponse = new ExchangeRateResponse(
            er.getId(),
            er.getYear(),
            er.getSourceCurrency(),
            er.getTargetCurrency(),
            er.getSourceToTargetFactor()
        );

        return Optional.of(erResponse);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<ExchangeRateResponse> retrieveAll(
        Long userId,
        Pageable pageable
    ) {
        Page<ExchangeRate> pageOfExchangeRates = exchangeRateRepository.findAllByUserId(
            userId,
            pageable
        );

        List<ExchangeRateResponse> exchangeRateResponses = new ArrayList<>();
        for (ExchangeRate er : pageOfExchangeRates.getContent()) {
            ExchangeRateResponse erR = new ExchangeRateResponse(
                er.getId(),
                er.getYear(),
                er.getSourceCurrency(),
                er.getTargetCurrency(),
                er.getSourceToTargetFactor()
            );
            exchangeRateResponses.add(erR);
        }

        PaginatedResponse<ExchangeRateResponse> paginatedResponse = new PaginatedResponse<>(
            exchangeRateResponses,
            new PaginationInfo(
                pageOfExchangeRates.getTotalElements(),
                pageable.getPageNumber(),
                pageable.getPageSize()
            )
        );

        return paginatedResponse;
    }

    /*
    The comment above `TransactionService.update` applies to the following method as well.
    */
    @Transactional
    public Optional<ExchangeRateResponse> update(
        Long userId,
        Integer year,
        String sourceCurrency,
        String targetCurrency,
        ExchangeRateRequestUpdate exchangeRateRequestUpdate
    ) {
        Optional<ExchangeRate> optionalExchangeRate = exchangeRateRepository
            .findByUserIdAndYearAndSourceCurrencyAndTargetCurrency(
                userId,
                year,
                sourceCurrency,
                targetCurrency
            )
        ;

        if (optionalExchangeRate.isEmpty()) {
            return Optional.empty();
        }

        ExchangeRate er = optionalExchangeRate.get();

        er.setSourceToTargetFactor(
            exchangeRateRequestUpdate.sourceToTargetFactor()
        );

        ExchangeRateResponse erR = new ExchangeRateResponse(
            er.getId(),
            er.getYear(),
            er.getSourceCurrency(),
            er.getTargetCurrency(),
            er.getSourceToTargetFactor()
        );

        return Optional.of(erR);
    }

    @Transactional
    public boolean delete(
        Long userId,
        Integer year,
        String sourceCurrency,
        String targetCurrency
    ) {
        Optional<ExchangeRate> optionalExchangeRate = exchangeRateRepository
            .findByUserIdAndYearAndSourceCurrencyAndTargetCurrency(
                userId,
                year,
                sourceCurrency,
                targetCurrency
            )
        ;

        if (optionalExchangeRate.isEmpty()) {
            return false;
        }

        ExchangeRate er = optionalExchangeRate.get();

        exchangeRateRepository.delete(er);

        return true;
    }

}

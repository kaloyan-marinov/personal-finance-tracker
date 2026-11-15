package com.kaloyan_marinov.personal_finance_tracker.totals;

import java.util.List;

public class MissingExchangeRatesException extends RuntimeException {

    private final List<MissingExchangeRate> missingExchangeRates;

    public MissingExchangeRatesException(
        List<MissingExchangeRate> missingExchangeRates
    ) {
        this.missingExchangeRates = missingExchangeRates;
    }

    public List<MissingExchangeRate> getMissingExchangeRates() {
        return missingExchangeRates;
    }

}

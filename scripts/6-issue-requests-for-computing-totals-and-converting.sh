#!/usr/bin/env bash

ONE_SECOND=1
FIVE_SECONDS=5

USER_1_USERNAME=jd
USER_1_EMAIL=john.doe@protonmail.com
USER_1_PASSWORD=123



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/users \
    username=${USER_1_USERNAME} \
    email=${USER_1_EMAIL} \
    password=${USER_1_PASSWORD}



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

TKN=$(
    set -a ;
    source .env ;
    http \
        --print=b \
        --auth "${USER_1_EMAIL}:${USER_1_PASSWORD}" \
        POST localhost:8080/api/v1/tokens \
        | jq \
            --raw-output \
            '.accessToken'
)



echo "sleeping for $FIVE_SECONDS second(s)"
sleep $FIVE_SECONDS



# Create transactions,
# and compute a given year's totals for each currency.
# (
# Run the current script against an empty database,
# because the script below creates the transactions anew on every run.
# )
#
# (The following starts a separate process through the script's shebang.
# Consequently, if the encompassing script is started with `bash -v <script>`,
# the separate process would not "inherit" the `-v`
# if it is not explicitly told to use a `-v`.)
bash -v "$(dirname "$0")/4-issue-requests-for-computing-totals.sh"



# Compute the totals for a year without any transactions.
echo "sleeping for $FIVE_SECONDS second(s)"
sleep $FIVE_SECONDS

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=1999&currency=USD' \
    Authorization:"Bearer ${TKN}"



# Attempt to compute the totals in a currency that fails validation.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=eur' \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=EURO' \
    Authorization:"Bearer ${TKN}"



# Attempt to compute the totals in EUR, before any exchange rate exists.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=EUR' \
    Authorization:"Bearer ${TKN}"



# Create an exchange rate,
# which is required to be able to compute the totals in EUR.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2025 \
    sourceCurrency=CHF \
    targetCurrency=EUR \
    sourceToTargetFactor:=1.07



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=EUR' \
    Authorization:"Bearer ${TKN}"



# Attempt to compute the totals in CHF.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=CHF' \
    Authorization:"Bearer ${TKN}"



# Attempt to compute the totals in a currency,
# which none of the transactions are in
# and which is not the `target_currency` of any record/row within the `exchange_rates` table.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=USD' \
    Authorization:"Bearer ${TKN}"



# Create only 1 of the missing records/rows within the `exchange_rates` table.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2025 \
    sourceCurrency=CHF \
    targetCurrency=USD \
    sourceToTargetFactor:=1.20



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=USD' \
    Authorization:"Bearer ${TKN}"



# Create all the still-missing records/rows within the `exchange_rates` table,
# and compute the totals in USD again.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2025 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.13



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/totals?year=2025&currency=USD' \
    Authorization:"Bearer ${TKN}"

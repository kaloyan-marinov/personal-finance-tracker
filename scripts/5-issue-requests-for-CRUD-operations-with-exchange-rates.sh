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



# Retrieve all exchange rates.
# (If you execute this script immediately after a fresh restart of the web application
# against an empty database,
# the HTTP response should consist of zero exchange rates.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}"



# Attempt to create exchange rates that fail validation.
# (None of the following requests should actually create a new exchange rate.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    sourceCurrency=EUR \
    targetCurrency=USD



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=-1.08



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.123456789



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    sourceCurrency=eur \
    targetCurrency=USD \
    sourceToTargetFactor:=1.08



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    sourceCurrency=EUR \
    targetCurrency=EUR \
    sourceToTargetFactor:=1



# Create several exchange rates.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2010 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.10



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2020 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.20



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2030 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.30



# Attempt to create an exchange rate whose key is identical to that of the most recently created one.
# (Unlike for transactions, this should fail with a 409 Conflict.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2030 \
    sourceCurrency=EUR \
    targetCurrency=USD \
    sourceToTargetFactor:=1.33



# Create an exchange rate in the opposite direction of an existing one.
# (That is a different key, so this should succeed.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}" \
    year:=2030 \
    sourceCurrency=USD \
    targetCurrency=EUR \
    sourceToTargetFactor:=0.76923077



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/exchange-rates?pageSize=3&pageNumber=1' \
    Authorization:"Bearer ${TKN}"



# Retrieve a single exchange rate.
nonexistent_key="2017/EUR/USD"

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    localhost:8080/api/v1/exchange-rates/$nonexistent_key \
    Authorization:"Bearer ${TKN}"



existent_key="2030/EUR/USD"

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/exchange-rates/$existent_key \
    Authorization:"Bearer ${TKN}"



# Update an exchange rate.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    PUT \
    localhost:8080/api/v1/exchange-rates/$nonexistent_key \
    Authorization:"Bearer ${TKN}" \
    sourceToTargetFactor:=1.17


# The following request should leave the (targeted) exchange rate unchanged.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    PUT \
    localhost:8080/api/v1/exchange-rates/$existent_key \
    Authorization:"Bearer ${TKN}" \
    sourceToTargetFactor:=null



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    PUT \
    localhost:8080/api/v1/exchange-rates/$existent_key \
    Authorization:"Bearer ${TKN}" \
    sourceToTargetFactor:=1.36



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}"



# Delete an exchange rate.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    DELETE \
    localhost:8080/api/v1/exchange-rates/$nonexistent_key \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    DELETE \
    localhost:8080/api/v1/exchange-rates/$existent_key \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/exchange-rates \
    Authorization:"Bearer ${TKN}"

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



# Retrieve all transactions.
# (If you execute this script immediately after a fresh restart of the web application,
# the HTTP response should consist of zero transactions.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}"



# Attempt to create transactions that fail validation.
# (Neither of the following requests should actually create a new transaction.)
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    currency=EUR \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2000 \
    amount:=-4.789 \
    currency=EUR \
    description='train ticket'



# Create several transactions.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2010 \
    amount:=-10 \
    currency=EUR \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2020 \
    amount:=-20 \
    currency=EUR \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2030 \
    amount:=-30 \
    currency=EUR \
    description='train ticket'



# Create a transaction that is identical to the most recently created one.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}" \
    year:=2030 \
    amount:=-30 \
    currency=EUR \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    'localhost:8080/api/v1/transactions?pageSize=3&pageNumber=1' \
    Authorization:"Bearer ${TKN}"



# Retrieve a single transaction.
nonexistent_id=17

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    localhost:8080/api/v1/transactions/$nonexistent_id \
    Authorization:"Bearer ${TKN}"



existent_id=3

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/transactions/$existent_id \
    Authorization:"Bearer ${TKN}"



# Update a transaction.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    PUT \
    localhost:8080/api/v1/transactions/$nonexistent_id \
    Authorization:"Bearer ${TKN}" \
    year:=2020 \
    amount:=-20 \
    currency=EUR \
    description='train ticket'


# The following request should leave the (targeted) transaction unchanged.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    PUT \
    localhost:8080/api/v1/transactions/$existent_id \
    Authorization:"Bearer ${TKN}" \
    year:=null \
    amount:=-30 \
    currency=EUR \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    PUT \
    localhost:8080/api/v1/transactions/$existent_id \
    Authorization:"Bearer ${TKN}" \
    year:=3060 \
    amount:=-60 \
    currency=USD \
    description='train ticket'



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}"



# Delete a transaction.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    DELETE \
    localhost:8080/api/v1/transactions/$nonexistent_id \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    DELETE \
    localhost:8080/api/v1/transactions/$existent_id \
    Authorization:"Bearer ${TKN}"



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    localhost:8080/api/v1/transactions \
    Authorization:"Bearer ${TKN}"

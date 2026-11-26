#!/usr/bin/env bash

ONE_SECOND=1
FIVE_SECONDS=5

USER_1_USERNAME=jd
USER_1_EMAIL=john.doe@protonmail.com
USER_1_PASSWORD=123
USER_1_ID=1

USER_2_USERNAME=ms
USER_2_EMAIL=mary.smith@protonmail.com
USER_2_PASSWORD=456
USER_2_ID=2



# Please note the different responses to these two requests:

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --verbose \
    POST \
    localhost:8080/api/v1/users

# Be advised that
# `--raw` needs `$ http --version` to be at least 3.0.
echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --verbose \
    --raw '{}' \
    POST \
    localhost:8080/api/v1/users



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/users \
    username=${USER_1_USERNAME} \
    email=${USER_1_EMAIL}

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

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/users \
    username=${USER_2_USERNAME} \
    email=${USER_1_EMAIL} \
    password=${USER_2_PASSWORD}

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/users \
    username=${USER_1_USERNAME} \
    email=${USER_2_EMAIL} \
    password=${USER_2_PASSWORD}

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    POST \
    localhost:8080/api/v1/users \
    username=${USER_2_USERNAME} \
    email=${USER_2_EMAIL} \
    password=${USER_2_PASSWORD}



echo "sleeping for $FIVE_SECONDS second(s)"
sleep $FIVE_SECONDS

http \
    --pretty=format \
    --print=hb \
    DELETE \
    localhost:8080/api/v1/users/2

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    --auth ${USER_1_EMAIL}:${USER_1_PASSWORD} \
    DELETE \
    localhost:8080/api/v1/users/${USER_2_ID}

echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND

http \
    --pretty=format \
    --print=hb \
    --auth ${USER_1_EMAIL}:${USER_1_PASSWORD} \
    DELETE \
    localhost:8080/api/v1/users/${USER_1_ID}

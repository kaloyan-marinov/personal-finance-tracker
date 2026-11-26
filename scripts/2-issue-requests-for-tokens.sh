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



echo "sleeping for $FIVE_SECONDS second(s)"
sleep $FIVE_SECONDS

http \
    --pretty=format \
    --verbose \
    POST localhost:8080/api/v1/tokens



echo "sleeping for $ONE_SECOND second(s)"
sleep $ONE_SECOND
# The quotes prevent a password with spaces or "glob characters" from breaking the command.
http \
    --pretty=format \
    --verbose \
    --auth "${USER_1_EMAIL}:${USER_1_PASSWORD}" \
    POST localhost:8080/api/v1/tokens

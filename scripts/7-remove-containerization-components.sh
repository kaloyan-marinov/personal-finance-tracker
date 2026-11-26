#!/usr/bin/env bash

podman container rm \
    --force \
    pft-backend-app-container


podman container rm \
    --force \
    pft-nicolaka-netshoot-container

podman container rm \
    --force \
    pft-mysql-container



podman volume rm \
    --force \
    pft-mysql-volume

# podman volume ls
# podman volume prune


podman network rm \
    --force \
    pft-network

# podman network ls
# podman network prune



ONE_SECOND=1

echo "sleeping for ${ONE_SECOND} second(s)"
sleep ${ONE_SECOND}

podman container ls -a

podman volume ls

podman network ls

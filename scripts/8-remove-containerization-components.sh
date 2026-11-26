#!/usr/bin/env bash

# A NOTE ABOUT THE HARD-CODED NAMES
#
# `podman compose` runs whichever Compose Provider is installed on the machine.
#
# The names hard-coded below come from `podman-compose`:
# the `_1` suffixes on container names
# and the `pod_pft-via-compose-provider` pod.
#
# With `docker-compose`,
# the containers would end in `-1`
# and no pod would be created,
# so this script would remove nothing.
#
# In other words,
# this script depends on a particular Compose Provider's naming scheme.

podman container rm \
    --force \
    pft-via-compose-provider_backend-app-service_1


podman container rm \
    --force \
    pft-via-compose-provider-but-not-really_netshoot-container

podman container rm \
    --force \
    pft-via-compose-provider_mysql-service_1



podman volume rm \
    --force \
    pft-via-compose-provider_mysql-volume

# podman volume ls
# podman volume prune


podman network rm \
    --force \
    pft-via-compose-provider_ntwrk

# podman network ls
# podman network prune



# Unlike the preceding commands which print the name of the removed component,
# the following one prints the pod's full ID (which is a hash and not a name).
podman pod rm \
    pod_pft-via-compose-provider



ONE_SECOND=1

echo "sleeping for ${ONE_SECOND} second(s)"
sleep ${ONE_SECOND}

podman container ls -a

podman volume ls

podman network ls

podman pod ls

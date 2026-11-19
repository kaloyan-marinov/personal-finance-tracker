#!/usr/bin/env bash

# A FEW WORDS OF CAUTION
#
# Some commands in this script are stored as a string in `cmd`,
# printed, and then executed via `eval "$cmd"`.
# None of them needs `eval` (none has a quoted argument containing spaces);
# it is used only to mirror the echo-then-run pattern of the other scripts in `scripts/`.
# That is safe here,
# because every `cmd` is built from literals within this script.
#
# `eval` is only dangerous
# when the string it runs contains data you don't control (script arguments, env vars, HTTP responses);
# here, every cmd="..." is a fixed string written into the script.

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

cmd="
podman container ls -a"
echo "${cmd}"
eval "${cmd}"

cmd="
podman volume ls"
echo "${cmd}"
eval "${cmd}"

cmd="
podman network ls"
echo "${cmd}"
eval "${cmd}"

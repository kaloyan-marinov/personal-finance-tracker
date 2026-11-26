# Prepare by creating re-usable constants

```shell
export COMPOSE_APPROACH_TAG=compose-approach-2026-11-26-21-09
```

Ensure that the Compose file is valid:

```shell
podman compose \
    --env-file .env \
    --file containerization/compose.yml \
    config
```



# (Optional) Verify that the Compose build honors the «ignorefile»

The Compose spec has no `ignorefile:` key under `build:`.
Instead, the «builder» is expected
to find `containerization/Containerfile.dockerignore` on its own,
because it is named after the «build file» and sits next to it.
Support for that naming convention depends on the «builder» version,
so this section shows how to check it.

To check whether the Compose build honors the «ignorefile»,
follow these steps:

1. Temporarily,
   change the `stage-build` stage of `containerization/Containerfile`
   like so:

   ```diff
   -COPY mvnw .
   -COPY .mvn .mvn
   -COPY pom.xml .
   +COPY . .
   +RUN ls -A
   ```

2. Build through the Compose Provider.
   (`--no-cache` matters:
   when the `RUN ls -A` layer is cached, its output does not get printed.)

   ```shell
   podman compose \
       --env-file .env \
       --file containerization/compose.yml \
       build \
       --no-cache \
       backend-app-service
   ```

3. Find the `RUN ls -A` step in the output.
   If the «ignorefile» was/is honored,
   it lists exactly the four allow-listed entries:

   ```
   [1/2] STEP 4/8: RUN ls -A
   .mvn
   mvnw
   pom.xml
   src
   ```

   If the «ignorefile» was/is <u>not</u> honored,
   the step lists the whole repository instead
   ```
   .env
   .git
   scripts
   target
   # ...
   ```

4. (Optional) To see the check fail:

   temporarily rename the «ignorefile»:
   ```shell
   mv \
       containerization/Containerfile.dockerignore \
       containerization/.containerignore
   ```

   repeat step 2
   and observe the whole repository being listed

   rename the «ignorefile» back:
   ```shell
   mv \
       containerization/.containerignore \
       containerization/Containerfile.dockerignore
   ```

5. Revert `containerization/Containerfile`:

   ```shell
   git restore containerization/Containerfile
   ```


# Bring up the whole stack for the application, and start serving the application

```shell
personal-finance-tracker $ podman compose \
    --env-file .env \
    --file containerization/compose.yml \
    up \
    --detach \
    --build
```

(
remark:
the preceding command puts the project's containers into one Podman pod
and names it `pod_<project name>`
)



Check the «health status» of the «database container»:

```shell
$ podman container inspect \
    --format='{{json .State.Health}}' \
    pft-via-compose-provider_mysql-service_1 \
    | jq
{
  "Status": "starting",
  "FailingStreak": 1,
  "Log": [
    {
      "Start": "2026-11-24T20:10:15.780878767+01:00",
      "End": "2026-11-24T20:10:15.79019753+01:00",
      "ExitCode": 1,
      "Output": "mysqladmin: [Warning] Using a password on the command line interface can be insecure.\n"
    }
  ]
}

$ podman container inspect \
    --format='{{json .State.Health}}' \
    pft-via-compose-provider_mysql-service_1 \
    | jq
{
  "Status": "healthy",
  "FailingStreak": 0,
  "Log": [
    {
      "Start": "2026-11-24T20:10:15.780878767+01:00",
      "End": "2026-11-24T20:10:15.79019753+01:00",
      "ExitCode": 1,
      "Output": "mysqladmin: [Warning] Using a password on the command line interface can be insecure.\n"
    },
    {
      "Start": "2026-11-24T20:10:31.585629805+01:00",
      "End": "2026-11-24T20:10:31.604134872+01:00",
      "ExitCode": 0,
      "Output": "mysqladmin: [Warning] Using a password on the command line interface can be insecure.\nmysqld is alive\n"
    }
  ]
}
```



After the whole stack for the application has been brought up,
the following containerization components should exist:

```shell
$ podman container ls -a
CONTAINER ID  IMAGE                                                              COMMAND               CREATED         STATUS                   PORTS                   NAMES
943326b08d24  docker.io/library/mysql:8.4.10                                     --character-set-s...  17 seconds ago  Up 18 seconds (healthy)  3306/tcp, 33060/tcp     pft-via-compose-provider_mysql-service_1
dc561b530193  localhost/pft-backend-app-image:compose-approach-2026-11-26-19-17                        17 seconds ago  Up 1 second              0.0.0.0:8080->8080/tcp  pft-via-compose-provider_backend-app-service_1

$ podman volume ls
DRIVER      VOLUME NAME
local       pft-via-compose-provider_mysql-volume

$ podman network ls
NETWORK ID    NAME                            DRIVER
3972e6841623  pft-via-compose-provider_ntwrk  bridge
2f259bab93aa  podman                          bridge

$ podman pod ls
POD ID        NAME                          STATUS      CREATED         INFRA ID    # OF CONTAINERS
435193a49743  pod_pft-via-compose-provider  Running     42 seconds ago              2
```



# Explain how another container can talk to the «database container»

```shell
$ podman container run \
    --network pft-via-compose-provider_ntwrk \
    --name pft-via-compose-provider-but-not-really_netshoot-container \
    -it \
    --rm \
    nicolaka/netshoot



39297713ee71  ~  dig ntwrk-alias-for-mysql-service

; <<>> DiG 9.20.23 <<>> ntwrk-alias-for-mysql-service
;; global options: +cmd
;; Got answer:
;; ->>HEADER<<- opcode: QUERY, status: NOERROR, id: 56720
;; flags: qr rd ra ad; QUERY: 1, ANSWER: 1, AUTHORITY: 0, ADDITIONAL: 1

;; OPT PSEUDOSECTION:
; EDNS: version: 0, flags:; udp: 1232
; COOKIE: 531483a5fad89917 (echoed)
;; QUESTION SECTION:
;ntwrk-alias-for-mysql-service. IN      A

;; ANSWER SECTION:
ntwrk-alias-for-mysql-service. 0 IN     A       10.89.0.2

;; Query time: 1 msec
;; SERVER: 10.89.0.1#53(10.89.0.1) (UDP)
;; WHEN: Wed Nov 25 21:01:51 UTC 2026
;; MSG SIZE  rcvd: 86



39297713ee71  ~  dig mysql-service

; <<>> DiG 9.20.23 <<>> mysql-service
;; global options: +cmd
;; Got answer:
;; ->>HEADER<<- opcode: QUERY, status: NOERROR, id: 20137
;; flags: qr rd ra ad; QUERY: 1, ANSWER: 1, AUTHORITY: 0, ADDITIONAL: 1

;; OPT PSEUDOSECTION:
; EDNS: version: 0, flags:; udp: 1232
; COOKIE: 5cba98bbac39d8b5 (echoed)
;; QUESTION SECTION:
;mysql-service.                 IN      A

;; ANSWER SECTION:
mysql-service.          0       IN      A       10.89.0.2

;; Query time: 1 msec
;; SERVER: 10.89.0.1#53(10.89.0.1) (UDP)
;; WHEN: Wed Nov 25 21:01:55 UTC 2026
;; MSG SIZE  rcvd: 70



39297713ee71  ~  dig pft-via-compose-provider_mysql-service_1

; <<>> DiG 9.20.23 <<>> pft-via-compose-provider_mysql-service_1
;; global options: +cmd
;; Got answer:
;; ->>HEADER<<- opcode: QUERY, status: NOERROR, id: 19640
;; flags: qr rd ra ad; QUERY: 1, ANSWER: 1, AUTHORITY: 0, ADDITIONAL: 1

;; OPT PSEUDOSECTION:
; EDNS: version: 0, flags:; udp: 1232
; COOKIE: 6b6cca1fbd64d870 (echoed)
;; QUESTION SECTION:
;pft-via-compose-provider_mysql-service_1. IN A

;; ANSWER SECTION:
pft-via-compose-provider_mysql-service_1. 0 IN A 10.89.0.2

;; Query time: 0 msec
;; SERVER: 10.89.0.1#53(10.89.0.1) (UDP)
;; WHEN: Wed Nov 25 21:02:11 UTC 2026
;; MSG SIZE  rcvd: 97
```



# Follow the logs of the «database container» and of the «backend-application container»

```shell
podman container logs \
    --follow \
    pft-via-compose-provider_mysql-service_1
```

```shell
podman container logs \
    --follow \
    pft-via-compose-provider_backend-app-service_1
```



# Issue HTTP requests to the application

Cf. the corresponding sub-section of [the `README.md` file](../README.md).



# Bring down the application stack without removing the content in its persistence layer

```shell
# Why `--env-file .env` is needed in the following command:
# `podman compose ... down` still reads and interpolates `compose.yml`.
#
# Without the `--volumes` flag, `podman compose ... down` leaves volumes alone.
#
# The following command removes each container in two steps:
# `podman stop` and then `podman rm`;
# each of those steps print the container name.
personal-finance-tracker $ podman compose \
    --env-file .env \
    --file containerization/compose.yml \
    down

pft-via-compose-provider_mysql-service_1
pft-via-compose-provider_backend-app-service_1
pft-via-compose-provider_backend-app-service_1
pft-via-compose-provider_mysql-service_1
73a19e3ecfc607c8cca2c15a2bcd430d1a66fca2f13ca0af60a6f5563dde062f
pft-via-compose-provider_ntwrk
```

```shell
$ podman container ls -a
CONTAINER ID  IMAGE       COMMAND     CREATED     STATUS      PORTS       NAMES

$ podman volume ls
DRIVER      VOLUME NAME
local       pft-via-compose-provider_mysql-volume

$ podman network ls
NETWORK ID    NAME        DRIVER
2f259bab93aa  podman      bridge

$ podman pod ls
POD ID      NAME        STATUS      CREATED     INFRA ID    # OF CONTAINERS
```

At the risk of stating the obvious,
running the command from the «Bring up the whole stack ...» section
would re-use the surviving volume.



# Clean up

```shell
# Augmenting the preceding section's command with the `--volumes` flag
# causes also the volumes to be removed.
personal-finance-tracker $ podman compose \
    --env-file .env \
    --file containerization/compose.yml \
    down \
    --volumes

pft-via-compose-provider_mysql-service_1
pft-via-compose-provider_backend-app-service_1
pft-via-compose-provider_backend-app-service_1
pft-via-compose-provider_mysql-service_1
pft-via-compose-provider_mysql-volume
dd6fdff6aa2dba6dc2dd0cb1f4484e8f3f181d6c640bc657f48e60e02dfd7294
pft-via-compose-provider_ntwrk
```

or, if the Compose Provider is `podman-compose`, it is alternatively possible to run

```shell
bash -v ./scripts/8-remove-containerization-components.sh
```

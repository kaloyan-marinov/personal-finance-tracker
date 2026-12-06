# Prepare by creating re-usable constants and containerization components

```shell
export VANILLA_APPROACH_TAG=vanilla-approach-2026-11-29-14-57
```

```shell
podman network create \
    pft-network

podman volume create \
    pft-mysql-volume
```



# Create an empty database

Run a «database container» within the already-created network:

```shell
podman container run \
    --network pft-network \
    --network-alias network-alias-for-pft-mysql-container \
    --name pft-mysql-container \
    --mount source=pft-mysql-volume,destination=/var/lib/mysql \
    --env-file .env \
    mysql:8.4.10 \
    --character-set-server=utf8mb4 \
    --collation-server=utf8mb4_bin \
    --mysql-native-password=ON
```

Wait until the `pft-mysql-container` is ready
<u>before</u> starting another container which needs to talk to `pft-mysql-container`.

Ways to check:

- run 
  ```shell
  podman container exec \
      pft-mysql-container \
      sh -c '
         mysqladmin ping \
             --host 127.0.0.1 \
             --user "$MYSQL_USER" \
             --password="$MYSQL_PASSWORD" \
             --silent
      '
  ```

- run `podman logs --follow pft-mysql-container`
  and watch for the 2nd time `ready for connections` is printed

  it is printed twice
  b/c the MySQL image starts
  - first, a temporary server (networking off)
  - and then, the real one



# Explain how another container can talk to the «database container»

[
This step is optional but instructive -
it closely follows the documentation on https://docs.docker.com/get-started/07_multi_container/#connect-to-mysql
]

Now that we know [that one] MySQL [container] is up and running, let’s use it!
But, the question is... how?
If we run another container on the same network,
how do we find the [MySQL] container (remember each container has its own IP address)?

To figure it out, we’re going to make use of the `nicolaka/netshoot` [image],
which ships with a lot of tools that are useful for
troubleshooting or debugging networking issues.

   1. Start a new container using the `nicolaka/netshoot` image.
      Make sure to connect it to the same network.

      ```shell
      $ podman container run \
         --network pft-network \
         --name pft-nicolaka-netshoot-container \
         -it \
         --rm \
         nicolaka/netshoot
      ```
   
   2. Inside the container, we’re going to use the `dig` command,
      which is a useful DNS tool.
      We’re going to look up the IP address for the hostname
      which we provided via the `--network-alias` option.

      ```shell
      afd4fa90b7f7  ~  dig network-alias-for-pft-mysql-container

      ; <<>> DiG 9.20.23 <<>> network-alias-for-pft-mysql-container
      ;; global options: +cmd
      ;; Got answer:
      ;; ->>HEADER<<- opcode: QUERY, status: NOERROR, id: 57571
      ;; flags: qr rd ra ad; QUERY: 1, ANSWER: 1, AUTHORITY: 0, ADDITIONAL: 1

      ;; OPT PSEUDOSECTION:
      ; EDNS: version: 0, flags:; udp: 1232
      ; COOKIE: 318884ce942c4138 (echoed)
      ;; QUESTION SECTION:
      ;network-alias-for-pft-mysql-container. IN A

      ;; ANSWER SECTION:
      network-alias-for-pft-mysql-container. 0 IN A   10.89.0.2

      ;; Query time: 0 msec
      ;; SERVER: 10.89.0.1#53(10.89.0.1) (UDP)
      ;; WHEN: Thu Nov 19 19:11:11 UTC 2026
      ;; MSG SIZE  rcvd: 94
      ```

      In the “ANSWER SECTION”,
      you will see an `A` record for `network-alias-for-pft-mysql-container`
      that resolves to `10.89.0.2`
      (your IP address will most likely have a different value).
      While `network-alias-for-pft-mysql-container` isn't normally a valid hostname,
      [Podman] was able to resolve it to the IP address of the container
      [which had been assigned] that network alias
      (remember the `--network-alias` flag we used earlier?).

      What this means is [that] our app
      only ... needs to connect to a host named `network-alias-for-pft-mysql-container`
      and it'll talk to the database!
      It doesn't get much simpler than that!



# Intermission: list the locations which are included in the «build context» upon running `podman image build ... .`

There's no dry-run flag for this.
The reliable check is to copy the whole «build context» into a throwaway image
and list its contents:

```shell
printf 'FROM docker.io/library/busybox:1.36\nCOPY . /ctx\nRUN du -sh /ctx && ls -A /ctx\n' \
    | \
    podman image build \
        --no-cache \
        --file - \
        --ignorefile containerization/Containerfile.dockerignore \
        .
STEP 1/3: FROM docker.io/library/busybox:1.36
STEP 2/3: COPY . /ctx
--> 289a4ee14c07
STEP 3/3: RUN du -sh /ctx && ls -A /ctx
672.0K  /ctx
.mvn
mvnw
pom.xml
src
COMMIT
--> 03c98012bdcc
03c98012bdcc21caeb69bc0d57302ff0564877a3516ca5c7eb7e62fbd7511f89
```



# Apply the database migrations

Liquibase runs on application startup.
Consequently, the next section(s) will cause all the database migrations to get applied.



# Build a backend-application image

```shell
podman image build \
    --file containerization/Containerfile \
    --ignorefile containerization/Containerfile.dockerignore \
    --tag pft-backend-app-image:${VANILLA_APPROACH_TAG} \
    .
```

Running the following command should give a non-root UID:

```shell
podman container run \
    --rm \
    --entrypoint id \
    pft-backend-app-image:${VANILLA_APPROACH_TAG}
```

You should see something like:
```
uid=998(pft_user) gid=998(pft_group) groups=998(pft_group)
```
The exact number may differ.
`--system` users usually get a UID below 1000.
What matters is that it's not `uid=0(root)`.



# Use a container to start (a process responsible for) serving the application

Run a «backend-application container» within the already-created network:

```shell
podman container run \
   --network pft-network \
   --name pft-backend-app-container \
   --env-file .env \
   --env SPRING_DATASOURCE_URL=jdbc:mysql://network-alias-for-pft-mysql-container:3306/pft-db \
   --publish 8080:8080 \
   pft-backend-app-image:${VANILLA_APPROACH_TAG}
```



# Issue HTTP requests to the application

Cf. the corresponding sub-section of [the `README.md` file](../README.md).



# Clean up

Remove all containerization components:

```shell
bash -v ./scripts/7-remove-containerization-components.sh
```

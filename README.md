# Introduction

`PersonalFinanceTracker` is a web application for tracking one's income, expenses, and wealth.

Problem:
A typical person lacks an easy way of computing her/his net worth.
That is partly due to the fact that
one's income, expenses, and wealth are scattered across
multiple bank accounts, investment accounts, retirement savings accounts, etc.

`PersonalFinanceTracker` provides a one-stop shop for
recording (the annual values of) one's income, expenses, and assets,
as well as computing one's net worth (as of a given year).



# Run the test suite

```shell
$ ./mvnw test
```

To run a single test case (with more logging output):

```shell
# The Surefire plugin passes `-D` properties on to the test JVM
# (and «Spring Boot» reads them, so the `logging.level.*` overrides apply).
#
# `-q` hides Maven's own output but not your application's log output.
$ ./mvnw \
    -q \
    test \
    -Dtest=TransactionControllerSingleUserCreateTests#create_1 \
    -Dlogging.level.org.springframework.security=DEBUG \
    -Dlogging.level.org.springframework.web=TRACE \
    -Dlogging.level.org.springframework.test=DEBUG \
    -Dlogging.level.org.hibernate.SQL=DEBUG \
    -Dspring.jpa.properties.hibernate.format_sql=true \
    -Dlogging.level.org.hibernate.orm.jdbc.bind=TRACE \
    -Dspring.jpa.properties.hibernate.use_sql_comments=true
```

```shell
# Maven reads the whole command line before it runs anything.
# It collects every `-q` and `-D...` into its settings
# and every bare word into the list of things to run.
# A bare word can be a lifecycle phase (`test`, `clean`, `package` and so on)
# or a plugin goal (`dependency:tree` and so on).
#
# So, the order of flags relative to `test` doesn't matter,
# which means that the preceding command and the following command run identically.
#
# (
# As an FYI:
#
# A commonly used pattern is `tool [options] goal`.
# With the goal alone on the last line,
# the thing being run is easy to spot,
# and each line above it is one flag you can add, remove or comment out.
# )
$ ./mvnw \
    -q \
    -Dtest='ExchangeRateControllerSingleUser*Tests' \
    -Dlogging.level.org.springframework.security=DEBUG \
    -Dlogging.level.org.springframework.web=TRACE \
    -Dlogging.level.org.springframework.test=DEBUG \
    -Dlogging.level.org.hibernate.SQL=DEBUG \
    -Dspring.jpa.properties.hibernate.format_sql=true \
    -Dlogging.level.org.hibernate.orm.jdbc.bind=TRACE \
    -Dspring.jpa.properties.hibernate.use_sql_comments=true \
    test ; \
    echo "exit code: $?"

# ...
exit code: 0
```



# Configure

```shell
$ cp \
    .env.template \
    .env

# Edit the newly-created file according to the instructions therein.
```



# Run the application from `localhost`

This section uses containerization components
for the sole purpose of getting a database up and running.
Having a database up and running is a prerequisite for starting to serve the application.



## Create an empty database

```shell
# Please note that
# passing `--env-file .env` gives the container `PFT_SECURITY_SECRET_KEY` and the Spring settings.
# That isn't harmful in local development,
# but should be attended to carefully in a real production deployment.
$ podman run \
    --name pft-mysql-container \
    --mount source=pft-mysql-volume,destination=/var/lib/mysql \
    --env-file .env \
    --publish $(sed -n 's/^MYSQL_PORT=//p' .env):$(sed -n 's/^MYSQL_PORT=//p' .env) \
    mysql:8.4.10 \
    --character-set-server=utf8mb4 \
    --collation-server=utf8mb4_bin \
    --mysql-native-password=ON
```

```shell
$ podman container exec \
    -it pft-mysql-container \
    /bin/bash

bash-5.1# mysql \
    -u pft-u \
    -p \
    pft-db
Enter password: <enter-the-requested-password>

mysql> SHOW TABLES;
Empty set (0.00 sec)
```



## Apply the database migrations

```shell
$ (
    set -a ;

    source .env ;

    ./mvnw -q clean compile liquibase:update \
        -Dliquibase.changeLogFile=db/changelog/db.changelog-master.mysql.sql ;
)

UPDATE SUMMARY
Run:                         17
Previously run:               0
Filtered out:                 0
-------------------------------
Total change sets:           17
```

```sql
mysql> SHOW TABLES;
+-----------------------+
| Tables_in_pft-db      |
+-----------------------+
| DATABASECHANGELOG     |
| DATABASECHANGELOGLOCK |
| exchange_rates        |
| transactions          |
| users                 |
+-----------------------+
5 rows in set (0.00 sec)

mysql> select ID, FILENAME, DATEEXECUTED from DATABASECHANGELOG;
+-----------------+--------------------------------------------+---------------------+
| ID              | FILENAME                                   | DATEEXECUTED        |
+-----------------+--------------------------------------------+---------------------+
| 1790882019121-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1791063470290-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1791224952245-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1791224952245-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1791224952245-3 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1791224952245-4 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1792698341395-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1792698341395-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1792698341395-3 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793049387342-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793049387342-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793308118386-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793308118386-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793529686613-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793529686613-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793629079887-1 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
| 1793629079887-2 | db/changelog/db.changelog-master.mysql.sql | 2026-11-03 20:35:09 |
+-----------------+--------------------------------------------+---------------------+
17 rows in set (0.00 sec)
```



## Use the command line to start (a process responsible for) serving the application

Use one of the following options.



<u>option 1: with Maven</u>

```shell
# Since the following line is wrapped in parentheses,
# it runs not in your current shell, but in a child process - in a sub-shell.
# After that sub-shell exits, no environment variables will remain set in the parent shell process.
#
# The first statement = Turn on the shell's "allexport" (auto-export) option.
# The command-line argument is NOT required
# but, when used, can help confirm which filter is rejecting an incoming HTTP request.

$ (
    set -a ;

    source ./.env ;

    ./mvnw spring-boot:run \
        -Dspring-boot.run.arguments="\
            # the SQL statement itself (multi-line, readable)
            --logging.level.org.springframework.security=DEBUG \
            --logging.level.org.springframework.web=TRACE \
            --logging.level.org.springframework.test=DEBUG \
            --logging.level.org.hibernate.SQL=DEBUG \
            --spring.jpa.properties.hibernate.format_sql=true \
            # the values bound to the ? placeholders (:userId, :year)
            --logging.level.org.hibernate.orm.jdbc.bind=TRACE \
            # optional: puts the source JPQL in a comment above the SQL
            --spring.jpa.properties.hibernate.use_sql_comments=true \
    " ;
)

# ...

# Running `SHOW TABLES;` in the `mysql` shell now will return:
```

```sql
mysql> SHOW TABLES;
+-----------------------+
| Tables_in_pft-db      |
+-----------------------+
| DATABASECHANGELOG     |
| DATABASECHANGELOGLOCK |
| exchange_rates        |
| transactions          |
| users                 |
+-----------------------+
5 rows in set (0.00 sec)

mysql> select ID, FILENAME, DATEEXECUTED from DATABASECHANGELOG;
-- The output should be identical to
-- the output of the above-noted preceding run of this same statement.
```



<u>option 2: build a «fat JAR» and run it</u>

build a single executable «fat JAR» file
(which contains all the necessary dependencies, classes, and resources)
and
run that

build the «fat JAR» file with
```shell
$ ./mvnw clean package
```

run the «fat JAR» file, as follows:
```shell
$ (
    set -a ;

    source ./.env ;

    java \
        -jar target/personal-finance-tracker-0.0.1-SNAPSHOT.jar ;
)
```



<u>option 3: from VS Code's GUI</u>

this relies on the «Debugger for Java» extension (`vscjava.vscode-java-debug`)
and on the launch configuration in `.vscode/launch.json`

- open the «Run and Debug» view

- in the dropdown,
  find the name specified in `.vscode/launch.json`

- select the name
  and press the green ▶ button



## Issue HTTP requests to the application

Use another terminal window:

```shell
# The following will work
# only if the HTTPie command line tool is installed on your machine.

# Create an empty database from scratch.

$ chmod u+x scripts/1-issue-requests-for-CRUD-operations-with-users.sh
$ scripts/1-issue-requests-for-CRUD-operations-with-users.sh

# Create an empty database from scratch.

$ chmod u+x scripts/2-issue-requests-for-tokens.sh
$ scripts/2-issue-requests-for-tokens.sh

# Create an empty database from scratch.

$ chmod u+x scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh
$ scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh

# Create an empty database from scratch.

$ chmod u+x scripts/4-issue-requests-for-computing-totals.sh
$ scripts/4-issue-requests-for-computing-totals.sh

# Create an empty database from scratch.

$ chmod u+x scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh
$ scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh

# Create an empty database from scratch.

$ chmod u+x scripts/6-issue-requests-for-computing-totals-and-converting.sh
$ scripts/6-issue-requests-for-computing-totals-and-converting.sh
```



## Clean up

Stop (the process responsible for) serving the application.

Remove the containerization components associated with the database:

```shell
$ \
    podman container rm \
        --force \
        pft-mysql-container \
    && \
    podman volume rm \
        --force \
        pft-mysql-volume
```



# Run the application using containerization



## Prepare by creating re-usable constants and containerization components

```shell
export HYPHENATED_YYYY_MM_DD_HH_MM=2026-11-19-22-17
```

```shell
podman network create \
    pft-network

podman volume create \
    pft-mysql-volume
```



## Create an empty database

Run a «database container» within the already-created network:

```shell
podman run \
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
  podman exec pft-mysql-container \
      sh -c 'mysqladmin ping -h 127.0.0.1 -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" --silent'
  ```

- run `podman logs --follow pft-mysql-container`
  and watch for the 2nd time `ready for connections` is printed

  it is printed twice
  b/c the MySQL image starts
  - first, a temporary server (networking off)
  - and then, the real one



## Explain how another container can talk to the «database container»

```shell
[
This step is optional but instructive
- it closely follows the documentation at https://docs.docker.com/get-started/07_multi_container/#connect-to-mysql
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

      $ podman container run \
         --name pft-nicolaka-netshoot-container \
         -it \
         --rm \
         --network pft-network \
         nicolaka/netshoot
   
   2. Inside the container, we’re going to use the `dig` command,
      which is a useful DNS tool.
      We’re going to look up the IP address for the hostname
      which we provided via the `--network-alias` option.

      ```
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
      that resolves to 10.89.0.2
      (your IP address will most likely have a different value).
      While `network-alias-for-pft-mysql-container` isn’t normally a valid hostname,
      [Podman] was able to resolve it to the IP address of the container
      [which had been assigned] that network alias
      (remember the `--network-alias` flag we used earlier?).

      What this means is [that] our app
      only ... needs to connect to a host named `network-alias-for-pft-mysql-container`
      and it’ll talk to the database!
      It doesn’t get much simpler than that!
```



## Intermission: list the locations which are included in the «build context» upon running `podman build ... .`

There's no dry-run flag for this.
The reliable check is to copy the whole «build context» into a throwaway image
and list its contents:

```shell
printf 'FROM docker.io/library/busybox:1.36\nCOPY . /ctx\nRUN du -sh /ctx && ls -A /ctx\n' \
    | \
    podman build \
        --no-cache \
        --file - \
        --ignorefile containerization/.containerignore \
        .
STEP 1/3: FROM docker.io/library/busybox:1.36
STEP 2/3: COPY . /ctx
--> 1448cce3d910
STEP 3/3: RUN du -sh /ctx && ls -A /ctx
632.0K  /ctx
.mvn
mvnw
pom.xml
src
COMMIT
--> 0a6bdf557f85
0a6bdf557f8502add8bd60b6d32b1db9b72b0327b514fa6fbc345d21c5bd0929
```



## Apply the database migrations

Liquibase runs on application startup.
Consequently, the next section(s) will cause all the database migrations to get applied.



## Build a backend-application image

```shell
podman build \
    --file containerization/Containerfile \
    --ignorefile containerization/.containerignore \
    --tag pft-backend-app-image:${HYPHENATED_YYYY_MM_DD_HH_MM} \
    .
```

Running the following command should give a non-root UID:

```shell
podman run \
    --rm \
    --entrypoint id \
    pft-backend-app-image:${HYPHENATED_YYYY_MM_DD_HH_MM}
```

You should see something like:
```
uid=998(pft_user) gid=998(pft_group) groups=998(pft_group)
```
The exact number may differ.
`--system` users usually get a UID below 1000.
What matters is that it's not `uid=0(root)`.



## Use a container to start (a process responsible for) serving the application

Run a backend-application container within the already-created network:

```shell
podman run \
   --network pft-network \
   --name pft-backend-app-container \
   --env-file .env \
   --env SPRING_DATASOURCE_URL=jdbc:mysql://network-alias-for-pft-mysql-container:3306/pft-db \
   --publish 8080:8080 \
   pft-backend-app-image:${HYPHENATED_YYYY_MM_DD_HH_MM}
```



## Issue HTTP requests to the application

Cf. the preceding sub-section with the same name.



## Clean up

Remove all containerization components:

```shell
./scripts/7-remove-containerization-components.sh
```

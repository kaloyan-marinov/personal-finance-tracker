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
    -Dtest='EndpointIndexSynchronizationTests#indexMatchesRegisteredMappings' \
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



# Choose one way of running the application

This document describes three ways of running the backend application:

- from `localhost`
- using vanilla containerization
- using containerization and a Compose Provider

All approaches serve the application on port `8080` of your machine,
so only one of them can run at a time.

If approach A is currently running
and you want to switch to approach B,
start by following the <u>Clean up</u> stage for A;
only after that should you go on to start B.

To check whether port `8080` is still taken, run:

```shell
lsof -i :8080
```

(no output means that the port is free)



# Explore a publicly available index of the application's endpoints

Whichever approach is running,
an «endpoint index» is served (without requiring any credentials) at
[`GET /`](http://localhost:8080/).
It is a JSON array with one entry per endpoint,
giving its `method`, `path`, `queryParameters`, `description`,
and which `authentication` it requires:

```shell
$ http localhost:8080/
```

To call the protected endpoints:

1. create a user via `POST /api/v1/users` (no credentials needed)
2. issue `POST /api/v1/tokens` with Basic Auth (the user's email and password)
   to obtain an access token
3. send that token as `Authorization: Bearer <token>` to every other endpoint

(`scripts/0-issue-request-for-index-of-endpoints.sh` to `scripts/6-...` show this flow in practice.)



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
$ podman container run \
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
    -u $MYSQL_USER \
    -p \
    $MYSQL_DATABASE
Enter password: <enter-the-requested-password>

mysql> SHOW TABLES;
Empty set (0.00 sec)
```

A slightly shorter way of achieving the same as the preceding snippet is as follows:

```shell
$ podman container exec \
    -it pft-mysql-container \
    /bin/bash -c '
        mysql \
        --user $MYSQL_USER \
        --password=$MYSQL_PASSWORD \
        $MYSQL_DATABASE
    '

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
#
# When you run any of the following scripts,
# be sure to wait for it to finish _before_ running another script.

# Create an empty database from scratch.

$ chmod u+x scripts/0-issue-request-for-index-of-endpoints.sh
$ bash -v scripts/0-issue-request-for-index-of-endpoints.sh \
    &> scripts/0-issue-request-for-index-of-endpoints.sh.log \
    & \
    echo $! > scripts/0-issue-request-for-index-of-endpoints.sh.pid

# Create an empty database from scratch.

$ chmod u+x scripts/1-issue-requests-for-CRUD-operations-with-users.sh
$ bash -v scripts/1-issue-requests-for-CRUD-operations-with-users.sh \
    &> scripts/1-issue-requests-for-CRUD-operations-with-users.sh.log \
    & \
    echo $! > scripts/1-issue-requests-for-CRUD-operations-with-users.sh.pid

# Create an empty database from scratch.

$ chmod u+x scripts/2-issue-requests-for-tokens.sh
$ bash -v scripts/2-issue-requests-for-tokens.sh \
    &> scripts/2-issue-requests-for-tokens.sh.log \
    & \
    echo $! > scripts/2-issue-requests-for-tokens.sh.pid

# Create an empty database from scratch.

$ chmod u+x scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh
$ bash -v ./scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh \
    &> ./scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh.log \
    & \
    echo $! > ./scripts/3-issue-requests-for-CRUD-operations-with-transactions.sh.pid

# Create an empty database from scratch.

$ chmod u+x scripts/4-issue-requests-for-computing-totals.sh
$ bash -v ./scripts/4-issue-requests-for-computing-totals.sh \
    &> ./scripts/4-issue-requests-for-computing-totals.sh.log \
    & \
    echo $! > ./scripts/4-issue-requests-for-computing-totals.sh.pid


# Create an empty database from scratch.

$ chmod u+x scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh
$ bash -v ./scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh \
    &> ./scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh.log \
    & \
    echo $! > ./scripts/5-issue-requests-for-CRUD-operations-with-exchange-rates.sh.pid

# Create an empty database from scratch.

$ chmod u+x scripts/6-issue-requests-for-computing-totals-and-converting.sh
$ bash -v ./scripts/6-issue-requests-for-computing-totals-and-converting.sh \
    &> ./scripts/6-issue-requests-for-computing-totals-and-converting.sh.log \
    & \
    echo $! > ./scripts/6-issue-requests-for-computing-totals-and-converting.sh.pid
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



# Run the application using vanilla containerization

See [this](docs/2026-11-20-19-23-30-run-the-app-using-vanilla-containerization.md).



# Run the application using containerization and a Compose Provider

See [this](docs/2026-11-25-22-59-30-run-the-app-using-containerization-and-a-compose-provider.md).

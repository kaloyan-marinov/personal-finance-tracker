package com.kaloyan_marinov.personal_finance_tracker.endpoint_index;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.kaloyan_marinov.personal_finance_tracker.PersonalFinanceTrackerApplication;

/*
These tests fail when the «endpoint index» returned by `GET /` drifts out of sync
with the controllers or with the matchers in `SecurityConfig`.
*/
@SpringBootTest(
    properties = {
        "spring.datasource.url=jdbc:h2:mem:test",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.mysql.sql",
        "pft.security.secret.key=secret-value-that-must-be-of-at-least-256-bits-aka-32-bytes"
    }
)
@AutoConfigureRestTestClient
/*
The following annotation is required,
because it creates a `MockMvc` bean that has the security filter chain,
and then the `RestTestClient` binds to the created `MockMvc` bean.
*/
@AutoConfigureMockMvc
class EndpointIndexSynchronizationTests {

    private static final String INDEX_ITSELF = "GET /";

    private static final String PATH_VARIABLE_PLACEHOLDER = "1";

    @Autowired
    private RestTestClient restTestClient;

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    /*
    The body is deserialized into an array (rather than directly into a `List`),
    because an array type - unlike `List<EndpointIndexEntry>` - survives type erasure
    and can therefore be passed as a plain `Class` object.

    The other option is the convention used in e.g. `ExchangeRateControllerSingleUserRetrieveTests`,
    namely a named `private static class TypeReferenceFor... extends ParameterizedTypeReference<...> {}`.
    That remains the right choice for a generic type like `PaginatedResponse<T>`,
    which cannot be replaced by an array type;
    for a top-level JSON array, however, the array type is simpler.
    */
    private List<EndpointIndexEntry> retrieveEndpointIndex() {
        EndpointIndexEntry[] endpointIndexEntries = restTestClient
            .get().uri("/")
            .exchange()
            .expectStatus().isEqualTo(HttpStatus.OK)
            .expectBody(EndpointIndexEntry[].class)
            .returnResult()
            .getResponseBody()
        ;

        return List.of(endpointIndexEntries);
    }

    /*
    Only this application's own controllers are taken into account;
    this excludes e.g. «Spring Boot»'s `BasicErrorController` (which is mapped to `/error`).

    A mapping that does not name an HTTP method (= accepts every HTTP method)
    is recorded with `*` as its method,
    so it can never match an entry in the index.
    */
    private Set<String> collectRegisteredMappings() {
        String applicationPackage = PersonalFinanceTrackerApplication.class.getPackageName();

        Set<String> registeredMappings = new TreeSet<>();
        for (var rMappingInfoHMethod : requestMappingHandlerMapping.getHandlerMethods().entrySet()) {
            RequestMappingInfo requestMappingInfo = rMappingInfoHMethod.getKey();
            HandlerMethod handlerMethod = rMappingInfoHMethod.getValue();

            if (!handlerMethod.getBeanType().getPackageName().startsWith(applicationPackage)) {
                continue;
            }

            Set<RequestMethod> requestMethods = requestMappingInfo.getMethodsCondition().getMethods();
            Set<String> methods = requestMethods.isEmpty()
                ? Set.of("*")
                : requestMethods
                    .stream()
                    .map(Enum::name)
                    .collect(Collectors.toSet())
            ;
            for (String method : methods) {
                for (String path : requestMappingInfo.getPatternValues()) {
                    registeredMappings.add(method + " " + path);
                }
            }
        }

        registeredMappings.remove(INDEX_ITSELF);

        return registeredMappings;
    }

    @Test
    void indexMatchesRegisteredMappings() {
        // Act.
        Set<String> observedMappings = retrieveEndpointIndex()
            .stream()
            .map(
                endpointIndexEntry -> endpointIndexEntry.method() + " " + endpointIndexEntry.path()
            )
            .collect(Collectors.toCollection(TreeSet::new))
        ;

        // Assert.
        Set<String> expectedMappings = collectRegisteredMappings();

        Assertions.assertEquals(
            expectedMappings,
            observedMappings
        );
    }

    /*
    For each entry in the index,
    a request without credentials should get a response
    that agrees with the entry's `authentication` value.

    (
    In contrast to `@Test` methods,
    a test factory is not itself a test case but rather a factory for test cases.
    )
    */
    @TestFactory
    Stream<DynamicTest> indexMatchesSecurityConfig() {
        List<EndpointIndexEntry> endpointIndexEntries = retrieveEndpointIndex();

        return endpointIndexEntries
            .stream()
            .map(
                endpointIndexEntry -> DynamicTest.dynamicTest(
                    endpointIndexEntry.method()
                    + " " + endpointIndexEntry.path()
                    + " (" + endpointIndexEntry.authentication() + ")",
                    () -> assertAuthenticationAgreesWith(endpointIndexEntry)
                )
        );
    }

    private void assertAuthenticationAgreesWith(EndpointIndexEntry endpointIndexEntry) {
        // Arrange.
        String uri = endpointIndexEntry
            .path()
            .replaceAll(
                "\\{[^}]+}",
                PATH_VARIABLE_PLACEHOLDER
            )
        ;

        // Act.
        RestTestClient.ResponseSpec responseSpec = restTestClient
            .method(HttpMethod.valueOf(endpointIndexEntry.method())).uri(uri)
            .exchange()
        ;

        // Assert.
        switch (endpointIndexEntry.authentication()) {
            case EndpointIndexController.BASIC_AUTH -> responseSpec
                .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
                .expectHeader().valueMatches("WWW-Authenticate", "Basic( .*)?")
            ;
            case EndpointIndexController.BEARER_AUTH -> responseSpec
                .expectStatus().isEqualTo(HttpStatus.UNAUTHORIZED)
                .expectHeader().valueMatches("WWW-Authenticate", "Bearer( .*)?")
            ;
            case EndpointIndexController.NO_AUTHENTICATION -> responseSpec
                .expectStatus().value(
                    status -> Assertions.assertNotEquals(
                        HttpStatus.UNAUTHORIZED.value(),
                        status
                    )
                )
            ;
            default -> Assertions.fail("Unknown `authentication` value: " + endpointIndexEntry.authentication());
        }
    }

}

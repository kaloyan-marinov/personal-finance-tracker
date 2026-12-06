package com.kaloyan_marinov.personal_finance_tracker.endpoint_index;

import java.util.List;

public record EndpointIndexEntry(
    String authentication,
    String description,
    String method,
    String path,
    List<EndpointIndexQueryParameter> queryParameters
) {
}

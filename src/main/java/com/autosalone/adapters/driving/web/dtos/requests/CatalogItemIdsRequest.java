package com.autosalone.adapters.driving.web.dtos.requests;

import java.util.Set;
import java.util.UUID;

public record CatalogItemIdsRequest(
        Set<UUID> catalogItemIds) {
}

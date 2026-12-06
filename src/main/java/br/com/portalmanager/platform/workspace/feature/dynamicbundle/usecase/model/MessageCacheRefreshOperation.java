package br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model;

import java.time.Instant;
import java.util.UUID;

public record MessageCacheRefreshOperation(
        UUID identifier,
        Status status,
        Instant acceptedAt,
        Instant startedAt,
        Instant finishedAt) {

    public enum Status {
        ACCEPTED,
        RUNNING,
        SUCCEEDED,
        FAILED
    }
}

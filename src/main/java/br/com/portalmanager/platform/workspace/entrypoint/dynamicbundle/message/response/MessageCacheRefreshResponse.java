package br.com.portalmanager.platform.workspace.entrypoint.dynamicbundle.message.response;

import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation;

import java.time.Instant;
import java.util.UUID;

public record MessageCacheRefreshResponse(
        UUID identifier,
        MessageCacheRefreshOperation.Status status,
        Instant acceptedAt,
        Instant startedAt,
        Instant finishedAt) {

    public static MessageCacheRefreshResponse from(MessageCacheRefreshOperation operation) {
        return new MessageCacheRefreshResponse(
                operation.identifier(), operation.status(), operation.acceptedAt(),
                operation.startedAt(), operation.finishedAt());
    }
}

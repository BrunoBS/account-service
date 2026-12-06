package br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.operations;

import br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration.MessageCacheSynchronizationService;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation.Status;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port.MessageCacheRefreshOperationStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class MessageCacheRefreshCoordinator {

    private static final Logger LOG = LoggerFactory.getLogger(MessageCacheRefreshCoordinator.class);
    private final MessageCacheSynchronizationService synchronizationService;
    private final TaskExecutor executor;
    private final MessageCacheRefreshOperationStore operationStore;

    public MessageCacheRefreshCoordinator(
            MessageCacheSynchronizationService synchronizationService,
            @Qualifier("applicationTaskExecutor") TaskExecutor executor,
            MessageCacheRefreshOperationStore operationStore) {
        this.synchronizationService = synchronizationService;
        this.executor = executor;
        this.operationStore = operationStore;
    }

    public MessageCacheRefreshOperation requestFullRefresh() {
        Instant acceptedAt = Instant.now();
        MessageCacheRefreshOperation operation = new MessageCacheRefreshOperation(
                UUID.randomUUID(), Status.ACCEPTED, acceptedAt, null, null);
        operationStore.save(operation);
        try {
            executor.execute(() -> refresh(operation.identifier()));
        } catch (RuntimeException failure) {
            operationStore.save(new MessageCacheRefreshOperation(
                    operation.identifier(), Status.FAILED, operation.acceptedAt(), null, Instant.now()));
            throw failure;
        }
        return operation;
    }

    public Optional<MessageCacheRefreshOperation> find(UUID identifier) {
        return operationStore.find(identifier);
    }

    private void refresh(UUID identifier) {
        Instant startedAt = Instant.now();
        MessageCacheRefreshOperation current = operationStore.find(identifier).orElse(null);
        if (current == null) return;
        operationStore.save(new MessageCacheRefreshOperation(
                identifier, Status.RUNNING, current.acceptedAt(), startedAt, null));
        try {
            synchronizationService.synchronizeAll();
            operationStore.save(new MessageCacheRefreshOperation(
                    identifier, Status.SUCCEEDED, current.acceptedAt(), startedAt, Instant.now()));
        } catch (RuntimeException failure) {
            operationStore.save(new MessageCacheRefreshOperation(
                    identifier, Status.FAILED, current.acceptedAt(), startedAt, Instant.now()));
            LOG.error("Manual Dynamic Bundle message cache refresh failed [operationId={}]", identifier, failure);
        }
    }
}

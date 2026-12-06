package br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration;

import br.com.portalmanager.platform.library.redis.api.store.RedisStore;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port.MessageCacheRefreshOperationStore;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

@Component
public class RedisMessageCacheRefreshOperationStore implements MessageCacheRefreshOperationStore {

    private static final String NAMESPACE = "workspace-message-cache-refresh";
    private static final String KEY_PREFIX = "operation:";
    private static final Duration RETENTION = Duration.ofHours(24);

    private final RedisStore store;

    public RedisMessageCacheRefreshOperationStore(RedisStore store) {
        this.store = store.withNamespace(NAMESPACE);
    }

    @Override
    public void save(MessageCacheRefreshOperation operation) {
        store.set(KEY_PREFIX + operation.identifier(), operation, RETENTION);
    }

    @Override
    public Optional<MessageCacheRefreshOperation> find(UUID identifier) {
        return store.get(KEY_PREFIX + identifier, MessageCacheRefreshOperation.class);
    }
}

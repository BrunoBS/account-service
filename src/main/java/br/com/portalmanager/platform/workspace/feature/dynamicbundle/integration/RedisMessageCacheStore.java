package br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration;

import br.com.portalmanager.platform.library.messaging.api.configuration.PlatformMessagingProperties;
import br.com.portalmanager.platform.library.messaging.api.model.ApiMessage;
import br.com.portalmanager.platform.library.redis.api.store.RedisKeyPage;
import br.com.portalmanager.platform.library.redis.api.store.RedisStore;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port.MessageCacheStore;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Writes message cache entries from Workspace without making Messaging responsible for publication. */
@Component
public class RedisMessageCacheStore implements MessageCacheStore {

    private static final String MESSAGE_PREFIX = "platform:message:";
    private static final String SOURCE_INDEX_PREFIX = MESSAGE_PREFIX + "source-index:";
    private static final int SCAN_COUNT = 500;
    private static final int WRITE_BATCH_SIZE = 500;
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final RedisStore store;

    public RedisMessageCacheStore(RedisStore store, PlatformMessagingProperties properties) {
        String namespace = properties.getCache().getNamespace();
        if (namespace == null || namespace.isBlank()) {
            namespace = PlatformMessagingProperties.DEFAULT_CACHE_NAMESPACE;
        }
        this.store = store.withNamespace(namespace.trim());
    }

    @Override
    public void replaceMessage(long messageId, Collection<ApiMessage> messages) {
        requireMessageId(messageId);
        Map<String, ApiMessage> current = cacheEntries(messages);
        String indexKey = sourceIndexKey(messageId);
        List<String> previousKeys = store.get(indexKey, STRING_LIST).orElseGet(List::of);

        if (!current.isEmpty()) {
            writeBatches(current);
        }
        List<String> removed = previousKeys.stream().filter(key -> !current.containsKey(key)).toList();
        if (!removed.isEmpty()) {
            store.deleteAll(removed);
        }
        if (current.isEmpty()) {
            store.delete(indexKey);
        } else {
            store.set(indexKey, List.copyOf(current.keySet()));
        }
    }

    @Override
    public void replaceAll(Map<Long, ? extends Collection<ApiMessage>> catalog) {
        Objects.requireNonNull(catalog, "catalog must not be null");
        Map<String, Object> desired = new LinkedHashMap<>();
        catalog.forEach((messageId, messages) -> {
            if (messageId == null) {
                throw new IllegalArgumentException("messageId must not be null");
            }
            requireMessageId(messageId);
            Map<String, ApiMessage> entries = cacheEntries(messages);
            desired.putAll(entries);
            if (!entries.isEmpty()) {
                desired.put(sourceIndexKey(messageId), List.copyOf(entries.keySet()));
            }
        });

        if (!desired.isEmpty()) {
            writeBatches(desired);
        }
        List<String> existing = scanKeys(MESSAGE_PREFIX);
        List<String> stale = existing.stream().filter(key -> !desired.containsKey(key)).toList();
        if (!stale.isEmpty()) {
            store.deleteAll(stale);
        }
    }

    private Map<String, ApiMessage> cacheEntries(Collection<ApiMessage> messages) {
        Objects.requireNonNull(messages, "messages must not be null");
        Map<String, ApiMessage> entries = new LinkedHashMap<>();
        for (ApiMessage message : messages) {
            Objects.requireNonNull(message, "message must not be null");
            entries.put(messageKey(message), message);
        }
        return entries;
    }

    private List<String> scanKeys(String prefix) {
        List<String> keys = new ArrayList<>();
        String cursor = "0";
        do {
            RedisKeyPage page = store.scan(prefix, cursor, SCAN_COUNT);
            keys.addAll(page.keys());
            cursor = page.cursor();
        } while (!"0".equals(cursor));
        return keys;
    }

    private void writeBatches(Map<String, ?> values) {
        List<Map.Entry<String, ?>> entries = new ArrayList<>(values.entrySet());
        for (int start = 0; start < entries.size(); start += WRITE_BATCH_SIZE) {
            Map<String, Object> batch = new LinkedHashMap<>();
            for (int index = start; index < Math.min(start + WRITE_BATCH_SIZE, entries.size()); index++) {
                Map.Entry<String, ?> entry = entries.get(index);
                batch.put(entry.getKey(), entry.getValue());
            }
            store.setAll(batch);
        }
    }

    private String messageKey(ApiMessage message) {
        return MESSAGE_PREFIX + message.messageKey() + ":" + message.locale();
    }

    private String sourceIndexKey(long messageId) {
        return SOURCE_INDEX_PREFIX + messageId;
    }

    private void requireMessageId(long messageId) {
        if (messageId <= 0) {
            throw new IllegalArgumentException("messageId must be positive");
        }
    }
}

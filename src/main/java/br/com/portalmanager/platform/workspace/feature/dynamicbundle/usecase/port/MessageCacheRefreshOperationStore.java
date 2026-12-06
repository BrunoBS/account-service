package br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port;

import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation;

import java.util.Optional;
import java.util.UUID;

public interface MessageCacheRefreshOperationStore {

    void save(MessageCacheRefreshOperation operation);

    Optional<MessageCacheRefreshOperation> find(UUID identifier);
}

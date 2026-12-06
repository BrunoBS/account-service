package br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port;

import br.com.portalmanager.platform.library.messaging.api.model.ApiMessage;

import java.util.Collection;
import java.util.Map;

/** Stores the runtime message cache owned by the Dynamic Bundle feature. */
public interface MessageCacheStore {

    void replaceMessage(long messageId, Collection<ApiMessage> messages);

    void replaceAll(Map<Long, ? extends Collection<ApiMessage>> catalog);
}

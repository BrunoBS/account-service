package br.com.portalmanager.platform.workspace.feature.dynamicbundle.facade.message;

import br.com.portalmanager.platform.library.authorization.api.annotation.AuthorizationRequired;
import br.com.portalmanager.platform.library.authorization.api.model.AuthorizationAction;
import br.com.portalmanager.platform.library.authorization.api.model.AuthorizationContext;
import br.com.portalmanager.platform.library.authorization.api.model.AuthorizationLevel;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.message.CreateMessageInput;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.message.MessageOutput;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.message.UpdateMessageInput;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.model.MessageCacheRefreshOperation;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.operations.MessageCacheRefreshCoordinator;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.operations.message.MessageCommandService;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.operations.message.MessageQueryService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class MessageFacade {

    private final MessageCommandService commandService;
    private final MessageQueryService queryService;
    private final MessageCacheRefreshCoordinator cacheRefreshCoordinator;

    public MessageFacade(
            MessageCommandService commandService,
            MessageQueryService queryService,
            MessageCacheRefreshCoordinator cacheRefreshCoordinator) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.cacheRefreshCoordinator = cacheRefreshCoordinator;
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.CREATE)
    public MessageOutput create(AuthorizationContext context, CreateMessageInput input) {
        return commandService.create(input);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.READ)
    public MessageOutput findByIdentifier(AuthorizationContext context, String messageIdentifier) {
        return queryService.findByIdentifier(messageIdentifier);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.READ)
    public Page<MessageOutput> findAll(
            AuthorizationContext context,
            String microserviceIdentifier,
            String lifecycle,
            String code,
            String messageKey,
            Pageable pageable) {
        return queryService.findAll(microserviceIdentifier, lifecycle, code, messageKey, pageable);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.UPDATE)
    public MessageOutput update(
            AuthorizationContext context, String messageIdentifier, UpdateMessageInput input) {
        return commandService.update(messageIdentifier, input);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.ACTIVATE)
    public MessageOutput activate(AuthorizationContext context, String messageIdentifier) {
        return commandService.activate(messageIdentifier);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.DEACTIVATE)
    public MessageOutput inactivate(AuthorizationContext context, String messageIdentifier) {
        return commandService.inactivate(messageIdentifier);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.DELETE)
    public void delete(AuthorizationContext context, String messageIdentifier) {
        commandService.delete(messageIdentifier);
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.UPDATE)
    public MessageCacheRefreshOperation refreshCache(AuthorizationContext context) {
        return cacheRefreshCoordinator.requestFullRefresh();
    }

    @AuthorizationRequired(level = AuthorizationLevel.ADM, action = AuthorizationAction.READ)
    public Optional<MessageCacheRefreshOperation> findCacheRefresh(
            AuthorizationContext context, UUID operationIdentifier) {
        return cacheRefreshCoordinator.find(operationIdentifier);
    }
}

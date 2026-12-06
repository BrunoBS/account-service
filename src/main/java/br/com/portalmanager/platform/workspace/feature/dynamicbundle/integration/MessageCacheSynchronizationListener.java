package br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class MessageCacheSynchronizationListener {

    private static final Logger log = LoggerFactory.getLogger(MessageCacheSynchronizationListener.class);

    private final MessageCacheSynchronizationService synchronizationService;

    public MessageCacheSynchronizationListener(MessageCacheSynchronizationService synchronizationService) {
        this.synchronizationService = synchronizationService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMessageChanged(MessageCacheChangedEvent event) {
        try {
            synchronizationService.synchronizeMessage(event.messageId());
        } catch (RuntimeException exception) {
            log.error("Dynamic Bundle message cache synchronization failed [messageId={}]", event.messageId(), exception);
        }
    }
}

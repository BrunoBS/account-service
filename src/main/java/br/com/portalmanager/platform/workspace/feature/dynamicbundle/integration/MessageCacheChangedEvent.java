package br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration;

public record MessageCacheChangedEvent(Long messageId) {

    public MessageCacheChangedEvent {
        if (messageId == null || messageId <= 0) {
            throw new IllegalArgumentException("messageId must be a positive value");
        }
    }
}

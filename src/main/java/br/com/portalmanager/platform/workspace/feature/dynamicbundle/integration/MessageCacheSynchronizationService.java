package br.com.portalmanager.platform.workspace.feature.dynamicbundle.integration;

import br.com.portalmanager.platform.library.messaging.api.cache.ApiMessageCachePublisher;
import br.com.portalmanager.platform.library.messaging.api.model.ApiMessage;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.domain.message.Message;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.domain.messagetranslator.MessageTranslator;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.repository.message.MessageRepository;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.repository.messagetranslator.MessageTranslatorRepository;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port.MicroserviceReferencePort;
import br.com.portalmanager.platform.workspace.feature.dynamicbundle.usecase.port.MicroserviceReferencePort.Reference;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class MessageCacheSynchronizationService {

    private static final Logger log = LoggerFactory.getLogger(MessageCacheSynchronizationService.class);

    private final MessageRepository messageRepository;
    private final MessageTranslatorRepository translatorRepository;
    private final MicroserviceReferencePort microservices;
    private final ApiMessageCachePublisher cachePublisher;

    public MessageCacheSynchronizationService(
            MessageRepository messageRepository,
            MessageTranslatorRepository translatorRepository,
            MicroserviceReferencePort microservices,
            ApiMessageCachePublisher cachePublisher) {
        this.messageRepository = messageRepository;
        this.translatorRepository = translatorRepository;
        this.microservices = microservices;
        this.cachePublisher = cachePublisher;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void synchronizeMessage(Long messageId) {
        if (messageId == null || messageId <= 0) {
            throw new IllegalArgumentException("messageId must be a positive value");
        }
        Message message = messageRepository.findById(messageId).orElse(null);
        if (message == null || message.isInactive()) {
            cachePublisher.replaceSource(messageId, List.of());
            return;
        }
        cachePublisher.replaceSource(messageId, runtimeMessages(message));
    }

    @Transactional(readOnly = true)
    public void synchronizeAll() {
        List<Message> messages = messageRepository.findAll();
        Collection<Long> microserviceIds = messages.stream()
                .filter(message -> !message.isInactive())
                .map(Message::getMicroserviceId)
                .distinct()
                .toList();
        Map<Long, Reference> references = microserviceIds.isEmpty()
                ? Map.of()
                : microservices.findByInternalIds(microserviceIds);
        Map<Long, Collection<ApiMessage>> snapshot = new LinkedHashMap<>();
        for (Message message : messages) {
            if (message.isInactive()) {
                continue;
            }
            Reference reference = references.get(message.getMicroserviceId());
            if (reference == null || microservices.findActiveByIdentifier(reference.identifier()).isEmpty()) {
                continue;
            }
            snapshot.put(message.getId(), toApiMessages(message, reference));
        }
        cachePublisher.replaceAll(snapshot);
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void synchronizeAtStartup() {
        try {
            synchronizeAll();
        } catch (RuntimeException exception) {
            log.error("Dynamic Bundle message cache reconciliation failed; current cache was not replaced", exception);
        }
    }

    private List<ApiMessage> runtimeMessages(Message message) {
        Reference reference = microservices.findByInternalIds(List.of(message.getMicroserviceId()))
                .get(message.getMicroserviceId());
        if (reference == null || microservices.findActiveByIdentifier(reference.identifier()).isEmpty()) {
            return List.of();
        }
        return toApiMessages(message, reference);
    }

    private List<ApiMessage> toApiMessages(Message message, Reference reference) {
        List<MessageTranslator> translators = translatorRepository.findAllByMessageId(message.getId());
        List<ApiMessage> runtimeMessages = new ArrayList<>();
        for (MessageTranslator translator : translators) {
            if (translator.isInactive()) {
                continue;
            }
            runtimeMessages.add(new ApiMessage(
                    message.getCode(),
                    reference.code() + "." + message.getMessageKey(),
                    translator.getLocale(),
                    translator.getDetail(),
                    translator.getSuggestion(),
                    message.getHttpStatus()));
        }
        return List.copyOf(runtimeMessages);
    }
}

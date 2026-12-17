package uk.gov.hmcts.reform.hmc.config;


import com.azure.core.util.ConfigurationBuilder;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import uk.gov.hmcts.reform.hmc.ApplicationParams;

import static uk.gov.hmcts.reform.hmc.constants.Constants.AMQP_CACHE;
import static uk.gov.hmcts.reform.hmc.constants.Constants.AMQP_CACHE_VALUE;
import static uk.gov.hmcts.reform.hmc.constants.Constants.CFT_HEARING_SERVICE;
import static uk.gov.hmcts.reform.hmc.constants.Constants.ERROR_SENDING_MESSAGE;
import static uk.gov.hmcts.reform.hmc.constants.Constants.HEARING_ID;
import static uk.gov.hmcts.reform.hmc.constants.Constants.HMCTS_DEPLOYMENT_ID;
import static uk.gov.hmcts.reform.hmc.constants.Constants.HMCTS_SERVICE_ID;
import static uk.gov.hmcts.reform.hmc.constants.Constants.TOPIC_HMC_TO_CFT;
import static uk.gov.hmcts.reform.hmc.constants.Constants.WRITE;

@Slf4j
@Component
public class MessageSenderToTopicConfiguration {

    private static final int MAX_SEND_ATTEMPTS = 3;

    private final ApplicationParams applicationParams;

    public MessageSenderToTopicConfiguration(ApplicationParams applicationParams) {
        this.applicationParams = applicationParams;
    }

    public void sendMessage(String message, String hmctsServiceId, String hearingId, String deploymentId) {
        try {
            sendMessageNow(message, hmctsServiceId, hearingId, deploymentId);
        } catch (Exception e) {
            logSendFailure(e, hearingId);
        }
    }

    public void sendMessageAfterCommit(String message, String hmctsServiceId, String hearingId, String deploymentId) {
        Runnable sendWithRetry = () -> sendMessageWithRetry(message, hmctsServiceId, hearingId, deploymentId);
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            sendWithRetry.run();
            return;
        }

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sendWithRetry.run();
            }
        });
    }

    private void sendMessageWithRetry(String message, String hmctsServiceId, String hearingId, String deploymentId) {
        for (int attempt = 1; attempt <= MAX_SEND_ATTEMPTS; attempt++) {
            try {
                sendMessageNow(message, hmctsServiceId, hearingId, deploymentId);
                return;
            } catch (Exception e) {
                if (attempt == MAX_SEND_ATTEMPTS) {
                    logSendFailure(e, hearingId);
                    return;
                }

                log.warn("Topic send attempt {} of {} failed for hearing {}. Retrying.",
                         attempt, MAX_SEND_ATTEMPTS, hearingId, e);
                try {
                    Thread.sleep(100L * attempt);
                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();
                    logSendFailure(interruptedException, hearingId);
                    return;
                }
            }
        }
    }

    protected void sendMessageNow(String message, String hmctsServiceId, String hearingId, String deploymentId) {
        try (ServiceBusSenderClient senderClient = new ServiceBusClientBuilder()
            .connectionString(applicationParams.getExternalConnectionString())
            .configuration(new ConfigurationBuilder()
                               .putProperty(AMQP_CACHE, AMQP_CACHE_VALUE)
                               .build())
            .sender()
            .topicName(applicationParams.getExternalTopicName())
            .buildClient()) {
            log.debug("Connected to Topic {}", applicationParams.getExternalTopicName());
            ServiceBusMessage serviceBusMessage = new ServiceBusMessage(message);
            serviceBusMessage.getApplicationProperties().put(HMCTS_SERVICE_ID, hmctsServiceId);
            serviceBusMessage.getApplicationProperties().put(HEARING_ID, hearingId);
            if (!StringUtils.isEmpty(deploymentId)) {
                serviceBusMessage.getApplicationProperties().put(HMCTS_DEPLOYMENT_ID, deploymentId);
            }
            log.debug("Sending request for hmctsServiceCode  :{} , {} , {} ",hmctsServiceId, message, deploymentId);
            senderClient.sendMessage(serviceBusMessage);
            log.debug("Message has been sent to the topic {}", applicationParams.getExternalTopicName());
        }
    }

    private void logSendFailure(Exception e, String hearingId) {
        log.error("Error while sending the message to topic:{}", e.getMessage());
        log.error(ERROR_SENDING_MESSAGE, CFT_HEARING_SERVICE, TOPIC_HMC_TO_CFT, WRITE, hearingId);
    }
}

package uk.gov.hmcts.reform.hmc.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import uk.gov.hmcts.reform.hmc.ApplicationParams;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class MessageSenderToTopicConfigurationTest {

    private final MessageSenderToTopicConfiguration sender =
        spy(new MessageSenderToTopicConfiguration(mock(ApplicationParams.class)));

    @AfterEach
    void clearTransactionSynchronization() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void sendsAfterCommitAndRetriesFailure() {
        TransactionSynchronizationManager.initSynchronization();
        doThrow(new RuntimeException("temporary send failure"))
            .doNothing()
            .when(sender).sendMessageNow("body", "service", "123", null);

        sender.sendMessageAfterCommit("body", "service", "123", null);

        verify(sender, times(0)).sendMessageNow("body", "service", "123", null);
        TransactionSynchronization synchronization =
            TransactionSynchronizationManager.getSynchronizations().getFirst();
        synchronization.afterCommit();

        verify(sender, times(2)).sendMessageNow("body", "service", "123", null);
    }

    @Test
    void doesNotSendWhenTransactionRollsBack() {
        TransactionSynchronizationManager.initSynchronization();

        sender.sendMessageAfterCommit("body", "service", "123", null);
        TransactionSynchronization synchronization =
            TransactionSynchronizationManager.getSynchronizations().getFirst();
        synchronization.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK);

        verify(sender, times(0)).sendMessageNow("body", "service", "123", null);
    }

    @Test
    void exhaustedRetriesDoNotThrowAfterCommit() {
        TransactionSynchronizationManager.initSynchronization();
        doThrow(new RuntimeException("send failure"))
            .when(sender).sendMessageNow("body", "service", "123", null);

        sender.sendMessageAfterCommit("body", "service", "123", null);
        TransactionSynchronizationManager.getSynchronizations().getFirst().afterCommit();

        verify(sender, times(3)).sendMessageNow("body", "service", "123", null);
    }
}

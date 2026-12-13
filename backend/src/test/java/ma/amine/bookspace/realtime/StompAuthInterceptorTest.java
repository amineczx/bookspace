package ma.amine.bookspace.realtime;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import ma.amine.bookspace.security.JwtService;
import ma.amine.bookspace.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.TestingAuthenticationToken;

class StompAuthInterceptorTest {

    private final StompAuthInterceptor interceptor =
            new StompAuthInterceptor(mock(JwtService.class), mock(UserRepository.class));

    @Test
    void refusesAnonymousConnectionSendAndWildcardSubscription() {
        refused(frame(StompCommand.CONNECT, null));
        refused(frame(StompCommand.SEND, "/topic/bookings"));
        refused(frame(StompCommand.SUBSCRIBE, "/queue/**"));
    }

    private void refused(Message<byte[]> message) {
        assertThatThrownBy(() -> interceptor.preSend(message, mock(MessageChannel.class)))
                .isInstanceOf(MessageDeliveryException.class);
    }

    private Message<byte[]> frame(StompCommand command, String destination) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        accessor.setUser(new TestingAuthenticationToken("user@bookspace.local", null));
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}

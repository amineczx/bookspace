package ma.amine.bookspace.realtime;

import java.util.List;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import ma.amine.bookspace.security.JwtService;
import ma.amine.bookspace.user.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/**
 * Authenticates the STOMP CONNECT frame with the JWT. Clients are read-only: they cannot send,
 * and may only subscribe to the destinations listed here (a wildcard would expose other users).
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

    private static final String PREFIX = "Bearer ";
    private static final Pattern SUBSCRIBABLE =
            Pattern.compile("/topic/bookings|/topic/rooms/\\d+|/user/queue/notifications");

    private final JwtService jwtService;
    private final UserRepository users;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null || accessor.getCommand() == null) {
            return message; // heartbeat
        }
        StompCommand command = accessor.getCommand();
        if (command == StompCommand.CONNECT || command == StompCommand.STOMP) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION)));
        } else if (command == StompCommand.SEND) {
            throw new MessageDeliveryException("Sending is not allowed");
        } else if (command == StompCommand.SUBSCRIBE && (accessor.getUser() == null
                || accessor.getDestination() == null
                || !SUBSCRIBABLE.matcher(accessor.getDestination()).matches())) {
            throw new MessageDeliveryException("Subscription refused");
        }
        return message;
    }

    private UsernamePasswordAuthenticationToken authenticate(String header) {
        if (header == null || !header.startsWith(PREFIX)) {
            throw new MessageDeliveryException("Authentication required");
        }
        return jwtService.subject(header.substring(PREFIX.length()))
                .flatMap(users::findByEmail)
                .map(user -> UsernamePasswordAuthenticationToken.authenticated(user.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))))
                .orElseThrow(() -> new MessageDeliveryException("Invalid token"));
    }
}

package ma.amine.bookspace.notification;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;
import lombok.extern.slf4j.Slf4j;
import ma.amine.bookspace.booking.BookingEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.HtmlUtils;

/** Sends once the booking is committed, in another thread, so the request never waits for SMTP. */
@Slf4j
@Component
public class BookingMailer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final JavaMailSender sender;
    private final String from;

    public BookingMailer(JavaMailSender sender, @Value("${app.mail.from}") String from) {
        this.sender = sender;
        this.from = from;
    }

    @Async
    @TransactionalEventListener
    public void on(BookingEvent event) {
        boolean created = event.type() == BookingEvent.Type.CREATED;
        String subject = (created ? "Réservation confirmée : " : "Réservation annulée : ") + event.title();
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
            helper.setFrom(from);
            helper.setTo(event.email());
            helper.setSubject(subject);
            helper.setText(html(event, created), true);
            sender.send(message);
        } catch (MessagingException | MailException e) {
            // The booking stands even if the mail server is down.
            log.warn("Booking e-mail not sent: {}", e.getMessage());
        }
    }

    private String html(BookingEvent event, boolean created) {
        return """
                <!DOCTYPE html>
                <html lang="fr">
                <body style="font-family: sans-serif; color: #222;">
                  <h2 style="color: %s;">%s</h2>
                  <p>Bonjour %s,</p>
                  <p>%s</p>
                  <table cellpadding="4">
                    <tr><td><b>Salle</b></td><td>%s</td></tr>
                    <tr><td><b>Titre</b></td><td>%s</td></tr>
                    <tr><td><b>Date</b></td><td>%s</td></tr>
                    <tr><td><b>Horaire</b></td><td>%s - %s</td></tr>
                    <tr><td><b>Participants</b></td><td>%d</td></tr>
                  </table>
                  <p>BookSpace</p>
                </body>
                </html>
                """.formatted(
                created ? "#1b5e20" : "#b71c1c",
                created ? "Réservation confirmée" : "Réservation annulée",
                HtmlUtils.htmlEscape(event.userName(), "UTF-8"),
                created ? "Votre réservation est enregistrée." : "Cette réservation a été annulée.",
                HtmlUtils.htmlEscape(event.roomName(), "UTF-8"),
                HtmlUtils.htmlEscape(event.title(), "UTF-8"),
                DATE.format(event.start()),
                TIME.format(event.start()),
                TIME.format(event.end()),
                event.participants());
    }
}

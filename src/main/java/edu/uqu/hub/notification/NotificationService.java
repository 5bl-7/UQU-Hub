package edu.uqu.hub.notification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
@Service
public class NotificationService {
 private final JdbcTemplate db;
 public NotificationService(JdbcTemplate db){this.db=db;}
 public void send(long recipient,String message,long bookingId){db.update("INSERT INTO notifications(recipient_id,message,related_booking_id) VALUES(?,?,?)",recipient,message,bookingId);}
}

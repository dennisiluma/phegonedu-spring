package com.phegonedu.notification.service;


import com.phegonedu.notification.dto.NotificationDTO;

public interface EmailService {

    void sendEmail(NotificationDTO notificationDTO);

}

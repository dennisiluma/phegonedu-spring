package com.phegon.notification.service;


import com.phegon.notification.dto.NotificationDTO;

public interface EmailService {

    void sendEmail(NotificationDTO notificationDTO);

}

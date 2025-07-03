package com.phegon.contact.service;

import com.phegon.contact.entity.ContactRequest;
import com.phegon.response.Response;

public interface ContactService {

    Response<ContactRequest> contactUs(ContactRequest contactRequest);
}

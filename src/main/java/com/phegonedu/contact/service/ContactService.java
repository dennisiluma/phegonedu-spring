package com.phegonedu.contact.service;

import com.phegonedu.contact.entity.ContactRequest;
import com.phegonedu.response.Response;

public interface ContactService {

    Response<ContactRequest> contactUs(ContactRequest contactRequest);
}

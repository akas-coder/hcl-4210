package com.hcl.SingleResposibility;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final SavesUser saveUser;
    private final SendEmail sendEmail;
    private final Validation validate;
    private final GetUser getUser;

    public void saveUser(){
        saveUser.save();;
    }

    public void sendEmail(){
        sendEmail.sendEmail();
    }

    public void validate(){
        validate.userValidation();
    }
    public List<String> getList(){
        return getUser.getList();
    }



}

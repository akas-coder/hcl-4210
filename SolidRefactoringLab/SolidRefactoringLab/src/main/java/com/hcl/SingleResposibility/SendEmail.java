package com.hcl.SingleResposibility;

import org.springframework.stereotype.Component;

@Component
public class SendEmail {
    public void sendEmail(){
        System.out.println("Email sent");
    }
}

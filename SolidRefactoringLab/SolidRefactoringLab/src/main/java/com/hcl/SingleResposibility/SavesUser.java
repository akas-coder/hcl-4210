package com.hcl.SingleResposibility;

import org.springframework.stereotype.Component;

@Component
public class SavesUser {
    public void save(){
        System.out.println("User Saved");
    }
}
